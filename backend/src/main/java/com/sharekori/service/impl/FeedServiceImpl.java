package com.sharekori.service.impl;

import com.sharekori.dto.FeedItemDto;
import com.sharekori.dto.NoteRequestDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.NoteRequest;
import com.sharekori.model.Resource;
import com.sharekori.model.Role;
import com.sharekori.model.User;
import com.sharekori.repository.FeedRepository;
import com.sharekori.repository.FeedRepository.ItemKey;
import com.sharekori.repository.NoteRequestRepository;
import com.sharekori.repository.ResourceAccessRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.FeedService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class FeedServiceImpl implements FeedService {

	private final FeedRepository feedRepository;
	private final ResourceRepository resourceRepository;
	private final NoteRequestRepository noteRequestRepository;
	private final ResourceAccessRepository resourceAccessRepository;
	private final UserRepository userRepository;

	public FeedServiceImpl(
			FeedRepository feedRepository,
			ResourceRepository resourceRepository,
			NoteRequestRepository noteRequestRepository,
			ResourceAccessRepository resourceAccessRepository,
			UserRepository userRepository
	) {
		this.feedRepository = feedRepository;
		this.resourceRepository = resourceRepository;
		this.noteRequestRepository = noteRequestRepository;
		this.resourceAccessRepository = resourceAccessRepository;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public PageResponse<FeedItemDto> getFeed(String scope, int page, int size) {
		User currentUser = userRepository.findByUsernameIgnoreCase(SecurityUtils.currentUsername())
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), 50);
		boolean connectionsOnly = "connections".equalsIgnoreCase(scope);

		long total = feedRepository.count(currentUser.getId(), connectionsOnly);
		long offset = (long) safePage * safeSize;
		List<FeedItemDto> items = List.of();
		if (offset < total) {
			var keys = feedRepository.findPage(currentUser.getId(), connectionsOnly, safeSize, offset);
			items = hydratePage(keys, currentUser);
		}
		int totalPages = (int) Math.min(Integer.MAX_VALUE, Math.ceilDiv(total, safeSize));
		return new PageResponse<>(items, safePage, safeSize, total, totalPages, offset + safeSize >= total);
	}

	private List<FeedItemDto> hydratePage(List<ItemKey> keys, User currentUser) {
		List<Long> resourceIds = keys.stream().filter(ItemKey::resource).map(ItemKey::id).toList();
		List<Long> requestIds = keys.stream().filter(key -> !key.resource()).map(ItemKey::id).toList();
		Map<ItemKey, FeedItemDto> itemsByKey = new HashMap<>();

		if (!resourceIds.isEmpty()) {
			Set<Long> unlockedIds = resourceAccessRepository.findUnlockedResourceIds(currentUser.getId(), resourceIds);
			for (Resource resource : resourceRepository.findByIdIn(resourceIds)) {
				boolean unlocked = resource.getUploader().getId().equals(currentUser.getId())
						|| currentUser.getRole() == Role.ADMIN
						|| resource.getPointCost() == 0
						|| unlockedIds.contains(resource.getId());
				itemsByKey.put(new ItemKey(resource.getId(), true), FeedItemDto.ofResource(ResourceDto.from(resource, unlocked)));
			}
		}
		if (!requestIds.isEmpty()) {
			for (NoteRequest request : noteRequestRepository.findByIdIn(requestIds)) {
				itemsByKey.put(new ItemKey(request.getId(), false), FeedItemDto.ofNoteRequest(NoteRequestDto.from(request)));
			}
		}
		return keys.stream().map(itemsByKey::get).toList();
	}
}
