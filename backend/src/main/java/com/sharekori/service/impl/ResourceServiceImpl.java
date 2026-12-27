package com.sharekori.service.impl;

import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.ResourceUnlockResponse;
import com.sharekori.exception.AppException;
import com.sharekori.model.PointTransactionType;
import com.sharekori.model.Resource;
import com.sharekori.model.ResourceAccess;
import com.sharekori.model.ResourceStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.ResourceAccessRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.FileStorageService;
import com.sharekori.service.PointService;
import com.sharekori.service.ResourceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
public class ResourceServiceImpl implements ResourceService {

	private static final int UPLOAD_REWARD_POINTS = 20;
	private static final int UNLOCK_ROYALTY_POINTS = 5;

	private final ResourceRepository resourceRepository;
	private final ResourceAccessRepository resourceAccessRepository;
	private final UserRepository userRepository;
	private final FileStorageService fileStorageService;
	private final PointService pointService;

	public ResourceServiceImpl(
			ResourceRepository resourceRepository,
			ResourceAccessRepository resourceAccessRepository,
			UserRepository userRepository,
			FileStorageService fileStorageService,
			PointService pointService
	) {
		this.resourceRepository = resourceRepository;
		this.resourceAccessRepository = resourceAccessRepository;
		this.userRepository = userRepository;
		this.fileStorageService = fileStorageService;
		this.pointService = pointService;
	}

	@Override
	@Transactional
	public ResourceDto uploadResource(
			MultipartFile file,
			String title,
			String description,
			String subject,
			String tags,
			int pointCost
	) {
		if (title == null || title.trim().length() < 3 || title.trim().length() > 150) {
			throw AppException.badRequest("Title must be between 3 and 150 characters");
		}
		if (subject == null || subject.trim().isEmpty() || subject.trim().length() > 80) {
			throw AppException.badRequest("Subject is required and must not exceed 80 characters");
		}
		String cleanDescription = description != null && !description.isBlank() ? description.trim() : null;
		String cleanTags = tags != null && !tags.isBlank() ? tags.trim() : null;
		if (cleanDescription != null && cleanDescription.length() > 1000) {
			throw AppException.badRequest("Description must not exceed 1000 characters");
		}
		if (cleanTags != null && cleanTags.length() > 250) {
			throw AppException.badRequest("Tags must not exceed 250 characters");
		}
		if (pointCost < 0 || pointCost > 500) {
			throw AppException.badRequest("Point cost must be between 0 and 500");
		}

		User uploader = getAuthenticatedUser();
		FileStorageService.StoredFile stored = fileStorageService.store(file);
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK) {
					fileStorageService.deleteIfExists(stored.storedFileName());
				}
			}
		});
		lockUser(uploader.getId());

		Resource resource = new Resource();
		resource.setUploader(uploader);
		resource.setTitle(title.trim());
		resource.setDescription(cleanDescription);
		resource.setSubject(subject.trim());
		resource.setTags(cleanTags);
		resource.setFileName(stored.originalFileName());
		resource.setStoredFileName(stored.storedFileName());
		resource.setFileType(stored.contentType());
		resource.setFileSize(stored.size());
		resource.setPointCost(pointCost);
		resource.setDownloadCount(0);
		resource.setStatus(ResourceStatus.ACTIVE);

		Resource saved = resourceRepository.save(resource);
		pointService.recordTransaction(
				uploader,
				UPLOAD_REWARD_POINTS,
				PointTransactionType.RESOURCE_UPLOAD,
				saved.getId(),
				"Uploaded resource: " + saved.getTitle()
		);

		return ResourceDto.from(saved, true);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<ResourceDto> searchResources(String subject, String query, Pageable pageable) {
		User currentUser = getAuthenticatedUser();
		String cleanSubject = (subject != null && !subject.isBlank()) ? subject.trim() : null;
		String cleanQuery = (query != null && !query.isBlank()) ? query.trim() : null;

		Page<Resource> page = resourceRepository.searchActiveResources(
				ResourceStatus.ACTIVE,
				cleanSubject,
				cleanQuery,
				pageable
		);

		List<Long> resourceIds = page.getContent().stream().map(Resource::getId).toList();
		Set<Long> unlockedIds = resourceIds.isEmpty()
				? Collections.emptySet()
				: resourceAccessRepository.findUnlockedResourceIds(currentUser.getId(), resourceIds);

		Page<ResourceDto> dtoPage = page.map(r -> ResourceDto.from(r, isUnlockedFor(currentUser, r, unlockedIds)));
		return PageResponse.from(dtoPage);
	}

	@Override
	@Transactional(readOnly = true)
	public ResourceDto getResourceById(Long id) {
		User currentUser = getAuthenticatedUser();
		Resource resource = resourceRepository.findWithUploaderById(id)
				.orElseThrow(() -> AppException.notFound("Resource not found"));

		boolean isAdmin = currentUser.getRole() == Role.ADMIN;
		boolean isOwner = resource.getUploader().getId().equals(currentUser.getId());
		if (resource.getStatus() != ResourceStatus.ACTIVE && !isAdmin && !isOwner) {
			throw AppException.notFound("Resource not found");
		}

		boolean unlocked = isOwner || isAdmin || resource.getPointCost() == 0
				|| resourceAccessRepository.existsByUserIdAndResourceId(currentUser.getId(), resource.getId());
		return ResourceDto.from(resource, unlocked);
	}

	@Override
	@Transactional
	public ResourceUnlockResponse unlockResource(Long id) {
		User currentUser = getAuthenticatedUser();
		Resource resource = findResourceForUpdate(id);
		long buyerId = currentUser.getId();
		long uploaderId = resource.getUploader().getId();

		if (resource.getStatus() != ResourceStatus.ACTIVE) {
			throw AppException.badRequest("This resource is not available for unlocking");
		}
		if (uploaderId == buyerId) {
			throw AppException.badRequest("You already own this resource");
		}
		if (resource.getPointCost() == 0) {
			return new ResourceUnlockResponse(resource.getId(), 0, currentUser.getPoints(), true);
		}
		// Reciprocal unlocks must acquire user locks in the same order.
		User first = lockUser(Math.min(buyerId, uploaderId));
		User second = lockUser(Math.max(buyerId, uploaderId));
		User buyer = buyerId < uploaderId ? first : second;
		User uploader = buyerId < uploaderId ? second : first;

		if (resourceAccessRepository.existsByUserIdAndResourceId(buyerId, resource.getId())) {
			throw AppException.conflict("You have already unlocked this resource");
		}

		int cost = resource.getPointCost();

		pointService.recordTransaction(
				buyer,
				-cost,
				PointTransactionType.RESOURCE_UNLOCK_SPEND,
				resource.getId(),
				"Unlocked resource: " + resource.getTitle()
		);

		resourceAccessRepository.save(new ResourceAccess(buyer, resource, cost));

		pointService.recordTransaction(
				uploader,
				UNLOCK_ROYALTY_POINTS,
				PointTransactionType.RESOURCE_UNLOCK_ROYALTY,
				resource.getId(),
				"Royalty earned from unlock of: " + resource.getTitle()
		);

		return new ResourceUnlockResponse(resource.getId(), cost, buyer.getPoints(), true);
	}

	@Override
	@Transactional
	public DownloadPayload downloadResource(Long id) {
		User currentUser = getAuthenticatedUser();
		Resource resource = findResourceForUpdate(id);

		boolean isAdmin = currentUser.getRole() == Role.ADMIN;
		boolean isOwner = resource.getUploader().getId().equals(currentUser.getId());
		if (resource.getStatus() == ResourceStatus.DELETED || (resource.getStatus() == ResourceStatus.HIDDEN && !isAdmin)) {
			throw AppException.notFound("Resource not found");
		}

		boolean canDownload = isOwner || isAdmin || resource.getPointCost() == 0
				|| resourceAccessRepository.existsByUserIdAndResourceId(currentUser.getId(), resource.getId());
		if (!canDownload) {
			throw AppException.forbidden("Please unlock this resource with points before downloading");
		}

		org.springframework.core.io.Resource file = fileStorageService.loadAsResource(resource.getStoredFileName());
		resource.setDownloadCount(resource.getDownloadCount() + 1);

		return new DownloadPayload(file, resource.getFileName(), resource.getFileType());
	}

	@Override
	@Transactional
	public ResourceDto updateResourceStatus(Long id, ResourceStatus status) {
		Resource resource = findResourceForUpdate(id);
		if (status == ResourceStatus.DELETED) {
			markDeleted(resource);
		} else {
			if (resource.getStatus() == ResourceStatus.DELETED) {
				throw AppException.conflict("Deleted resources cannot be restored or hidden");
			}
			if (resource.getStatus() == ResourceStatus.HIDDEN && status == ResourceStatus.ACTIVE) {
				fileStorageService.loadAsResource(resource.getStoredFileName());
			}
			resource.setStatus(status);
		}
		return ResourceDto.from(resource, true);
	}

	@Override
	@Transactional
	public void deleteResource(Long id) {
		User currentUser = getAuthenticatedUser();
		Resource resource = findResourceForUpdate(id);

		boolean isAdmin = currentUser.getRole() == Role.ADMIN;
		boolean isOwner = resource.getUploader().getId().equals(currentUser.getId());
		if (!isOwner && !isAdmin) {
			throw AppException.forbidden("You do not have permission to delete this resource");
		}

		markDeleted(resource);
	}

	private void markDeleted(Resource resource) {
		resource.setStatus(ResourceStatus.DELETED);
		String storedFileName = resource.getStoredFileName();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				fileStorageService.deleteIfExists(storedFileName);
			}
		});
	}

	private Resource findResourceForUpdate(Long id) {
		return resourceRepository.findByIdForUpdate(id)
				.orElseThrow(() -> AppException.notFound("Resource not found"));
	}

	private User lockUser(Long id) {
		return userRepository.findByIdForUpdate(id)
				.orElseThrow(() -> AppException.notFound("User not found"));
	}

	private User getAuthenticatedUser() {
		String username = SecurityUtils.currentUsername();
		return userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
	}

	private boolean isUnlockedFor(User user, Resource resource, Set<Long> unlockedIds) {
		return resource.getUploader().getId().equals(user.getId())
				|| user.getRole() == Role.ADMIN
				|| resource.getPointCost() == 0
				|| unlockedIds.contains(resource.getId());
	}
}
