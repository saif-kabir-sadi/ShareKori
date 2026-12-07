package com.sharekori.service.impl;

import com.sharekori.dto.FeedItemDto;
import com.sharekori.dto.NoteRequestDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.ConnectionStatus;
import com.sharekori.model.NoteRequest;
import com.sharekori.model.NoteRequestStatus;
import com.sharekori.model.Resource;
import com.sharekori.model.ResourceStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.ConnectionRepository;
import com.sharekori.repository.NoteRequestRepository;
import com.sharekori.repository.ResourceAccessRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.FeedService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class FeedServiceImpl implements FeedService {

	private final ResourceRepository resourceRepository;
	private final NoteRequestRepository noteRequestRepository;
	private final ResourceAccessRepository resourceAccessRepository;
	private final ConnectionRepository connectionRepository;
	private final UserRepository userRepository;

	public FeedServiceImpl(
			ResourceRepository resourceRepository,
			NoteRequestRepository noteRequestRepository,
			ResourceAccessRepository resourceAccessRepository,
			ConnectionRepository connectionRepository,
			UserRepository userRepository
	) {
		this.resourceRepository = resourceRepository;
		this.noteRequestRepository = noteRequestRepository;
		this.resourceAccessRepository = resourceAccessRepository;
		this.connectionRepository = connectionRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<FeedItemDto> getFeed(String scope, int page, int size) {
		User currentUser = getAuthenticatedUser();
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), 50);
		int fetchLimit = Math.min((safePage + 1) * safeSize, 250);
		Pageable topN = PageRequest.of(0, fetchLimit);

		boolean connectionsOnly = "connections".equalsIgnoreCase(scope);

		List<Resource> resources;
		List<NoteRequest> requests;
		long totalElements;

		if (connectionsOnly) {
			List<Long> authorIds = new ArrayList<>(
					connectionRepository.findConnectedUserIds(currentUser.getId(), ConnectionStatus.ACCEPTED)
			);
			authorIds.add(currentUser.getId());

			resources = resourceRepository.findByStatusAndUploaderIdInOrderByCreatedAtDesc(
					ResourceStatus.ACTIVE, authorIds, topN
			);
			requests = noteRequestRepository.findByStatusAndRequesterIdInOrderByCreatedAtDesc(
					NoteRequestStatus.OPEN, authorIds, topN
			);
			totalElements = resourceRepository.countByStatusAndUploaderIdIn(ResourceStatus.ACTIVE, authorIds)
					+ noteRequestRepository.countByStatusAndRequesterIdIn(NoteRequestStatus.OPEN, authorIds);
		} else {
			resources = resourceRepository.findByStatusOrderByCreatedAtDesc(ResourceStatus.ACTIVE, topN);
			requests = noteRequestRepository.findByStatusOrderByCreatedAtDesc(NoteRequestStatus.OPEN, topN);
			totalElements = resourceRepository.countByStatus(ResourceStatus.ACTIVE)
					+ noteRequestRepository.countByStatus(NoteRequestStatus.OPEN);
		}

		List<Long> resourceIds = resources.stream().map(Resource::getId).toList();
		Set<Long> unlockedIds = resourceIds.isEmpty()
				? Collections.emptySet()
				: resourceAccessRepository.findUnlockedResourceIds(currentUser.getId(), resourceIds);

		List<FeedItemDto> combined = new ArrayList<>(resources.size() + requests.size());
		for (Resource resource : resources) {
			boolean unlocked = resource.getUploader().getId().equals(currentUser.getId())
					|| currentUser.getRole() == Role.ADMIN
					|| resource.getPointCost() == 0
					|| unlockedIds.contains(resource.getId());
			combined.add(FeedItemDto.ofResource(ResourceDto.from(resource, unlocked)));
		}
		for (NoteRequest noteRequest : requests) {
			combined.add(FeedItemDto.ofNoteRequest(NoteRequestDto.from(noteRequest)));
		}

		combined.sort(Comparator.comparing(FeedItemDto::createdAt).reversed());

		int fromIndex = Math.min(safePage * safeSize, combined.size());
		int toIndex = Math.min(fromIndex + safeSize, combined.size());
		List<FeedItemDto> pageItems = combined.subList(fromIndex, toIndex);

		int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);
		boolean last = safePage >= Math.max(0, totalPages - 1);

		return new PageResponse<>(pageItems, safePage, safeSize, totalElements, totalPages, last);
	}

	private User getAuthenticatedUser() {
		String username = SecurityUtils.currentUsername();
		return userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
	}
}
