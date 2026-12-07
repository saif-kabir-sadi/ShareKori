package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.CreateNoteRequestDto;
import com.sharekori.dto.NoteRequestDto;
import com.sharekori.dto.PageResponse;
import com.sharekori.model.NoteRequestStatus;
import com.sharekori.service.NoteRequestService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/requests")
public class NoteRequestController {

	private final NoteRequestService noteRequestService;

	public NoteRequestController(NoteRequestService noteRequestService) {
		this.noteRequestService = noteRequestService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<NoteRequestDto>> createRequest(
			@Valid @RequestBody CreateNoteRequestDto request
	) {
		NoteRequestDto created = noteRequestService.createRequest(request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Note request posted to the feed", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<NoteRequestDto>>> listRequests(
			@RequestParam(required = false) NoteRequestStatus status,
			@RequestParam(required = false) String subject,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "12") int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
		return ResponseEntity.ok(ApiResponse.ok(noteRequestService.listRequests(status, subject, pageable)));
	}

	@PostMapping(value = "/{id}/fulfill", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<NoteRequestDto>> fulfillRequest(
			@PathVariable Long id,
			@RequestParam("file") MultipartFile file,
			@RequestParam(value = "title", required = false) String title,
			@RequestParam(value = "description", required = false) String description,
			@RequestParam(value = "subject", required = false) String subject,
			@RequestParam(value = "tags", required = false) String tags,
			@RequestParam(value = "pointCost", defaultValue = "10") int pointCost
	) {
		NoteRequestDto fulfilled = noteRequestService.fulfillRequest(
				id, file, title, description, subject, tags, pointCost
		);
		return ResponseEntity.ok(ApiResponse.ok("Note request fulfilled! Bonus points awarded.", fulfilled));
	}

	@PatchMapping("/{id}/close")
	public ResponseEntity<ApiResponse<NoteRequestDto>> closeRequest(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok("Note request closed", noteRequestService.closeRequest(id)));
	}
}
