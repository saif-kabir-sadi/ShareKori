package com.sharekori.service.impl;

import com.sharekori.dto.CreateNoteRequestDto;
import com.sharekori.dto.NoteRequestDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.exception.AppException;
import com.sharekori.model.NoteRequest;
import com.sharekori.model.NoteRequestStatus;
import com.sharekori.model.PointTransactionType;
import com.sharekori.model.Resource;
import com.sharekori.model.User;
import com.sharekori.repository.NoteRequestRepository;
import com.sharekori.repository.ResourceRepository;
import com.sharekori.repository.UserRepository;
import com.sharekori.security.SecurityUtils;
import com.sharekori.service.NoteRequestService;
import com.sharekori.service.PointService;
import com.sharekori.service.ResourceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class NoteRequestServiceImpl implements NoteRequestService {

	private final NoteRequestRepository noteRequestRepository;
	private final UserRepository userRepository;
	private final ResourceRepository resourceRepository;
	private final ResourceService resourceService;
	private final PointService pointService;

	public NoteRequestServiceImpl(
			NoteRequestRepository noteRequestRepository,
			UserRepository userRepository,
			ResourceRepository resourceRepository,
			ResourceService resourceService,
			PointService pointService
	) {
		this.noteRequestRepository = noteRequestRepository;
		this.userRepository = userRepository;
		this.resourceRepository = resourceRepository;
		this.resourceService = resourceService;
		this.pointService = pointService;
	}

	@Override
	@Transactional
	public NoteRequestDto createRequest(CreateNoteRequestDto request) {
		User requester = getAuthenticatedUser();

		NoteRequest noteRequest = new NoteRequest();
		noteRequest.setRequester(requester);
		noteRequest.setTitle(request.title().trim());
		noteRequest.setDescription(request.description() != null && !request.description().isBlank()
				? request.description().trim()
				: null);
		noteRequest.setSubject(request.subject().trim());
		noteRequest.setBountyPoints(request.bountyPoints());
		noteRequest.setStatus(NoteRequestStatus.OPEN);

		return NoteRequestDto.from(noteRequestRepository.save(noteRequest));
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<NoteRequestDto> listRequests(NoteRequestStatus status, String subject, Pageable pageable) {
		String cleanSubject = (subject != null && !subject.isBlank()) ? subject.trim() : null;
		Page<NoteRequestDto> page = noteRequestRepository
				.findRequests(status, cleanSubject, pageable)
				.map(NoteRequestDto::from);
		return PageResponse.from(page);
	}

	@Override
	@Transactional
	public NoteRequestDto fulfillRequest(
			Long requestId,
			MultipartFile file,
			String title,
			String description,
			String subject,
			String tags,
			int pointCost
	) {
		User fulfiller = getAuthenticatedUser();
		NoteRequest noteRequest = noteRequestRepository.findWithDetailsById(requestId)
				.orElseThrow(() -> AppException.notFound("Note request not found"));

		if (noteRequest.getStatus() != NoteRequestStatus.OPEN) {
			throw AppException.badRequest("This note request is no longer open");
		}
		if (noteRequest.getRequester().getId().equals(fulfiller.getId())) {
			throw AppException.badRequest("You cannot fulfill your own note request");
		}

		String resolvedTitle = (title != null && !title.isBlank()) ? title : noteRequest.getTitle();
		String resolvedSubject = (subject != null && !subject.isBlank()) ? subject : noteRequest.getSubject();

		ResourceDto uploaded = resourceService.uploadResource(
				file, resolvedTitle, description, resolvedSubject, tags, pointCost
		);
		Resource resource = resourceRepository.getReferenceById(uploaded.id());

		noteRequest.setFulfilledResource(resource);
		noteRequest.setFulfilledBy(fulfiller);
		noteRequest.setStatus(NoteRequestStatus.FULFILLED);
		NoteRequest saved = noteRequestRepository.save(noteRequest);

		if (noteRequest.getBountyPoints() > 0) {
			pointService.recordTransaction(
					fulfiller,
					noteRequest.getBountyPoints(),
					PointTransactionType.REQUEST_FULFILL_BONUS,
					saved.getId(),
					"Fulfilled note request: " + saved.getTitle()
			);
		}

		return NoteRequestDto.from(saved);
	}

	@Override
	@Transactional
	public NoteRequestDto closeRequest(Long requestId) {
		User currentUser = getAuthenticatedUser();
		NoteRequest noteRequest = noteRequestRepository.findWithDetailsById(requestId)
				.orElseThrow(() -> AppException.notFound("Note request not found"));

		if (!noteRequest.getRequester().getId().equals(currentUser.getId())) {
			throw AppException.forbidden("Only the requester can close this note request");
		}
		if (noteRequest.getStatus() != NoteRequestStatus.OPEN) {
			throw AppException.badRequest("Only open requests can be closed");
		}

		noteRequest.setStatus(NoteRequestStatus.CLOSED);
		return NoteRequestDto.from(noteRequestRepository.save(noteRequest));
	}

	private User getAuthenticatedUser() {
		String username = SecurityUtils.currentUsername();
		return userRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> AppException.notFound("Authenticated user not found"));
	}
}
