package com.sharekori.service;

import com.sharekori.dto.CreateNoteRequestDto;
import com.sharekori.dto.NoteRequestDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.model.NoteRequestStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface NoteRequestService {

	NoteRequestDto createRequest(CreateNoteRequestDto request);

	PageResponse<NoteRequestDto> listRequests(NoteRequestStatus status, String subject, Pageable pageable);

	NoteRequestDto fulfillRequest(
			Long requestId,
			MultipartFile file,
			String title,
			String description,
			String subject,
			String tags,
			int pointCost
	);

	NoteRequestDto closeRequest(Long requestId);
}
