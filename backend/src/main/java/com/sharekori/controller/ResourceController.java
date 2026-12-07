package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.ResourceUnlockResponse;
import com.sharekori.service.ResourceService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

	private final ResourceService resourceService;

	public ResourceController(ResourceService resourceService) {
		this.resourceService = resourceService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<ResourceDto>> uploadResource(
			@RequestParam("file") MultipartFile file,
			@RequestParam("title") String title,
			@RequestParam(value = "description", required = false) String description,
			@RequestParam("subject") String subject,
			@RequestParam(value = "tags", required = false) String tags,
			@RequestParam(value = "pointCost", defaultValue = "10") int pointCost
	) {
		ResourceDto created = resourceService.uploadResource(file, title, description, subject, tags, pointCost);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Resource shared successfully! You earned 20 points.", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<ResourceDto>>> searchResources(
			@RequestParam(required = false) String subject,
			@RequestParam(required = false, name = "q") String query,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "12") int size
	) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), 50);
		Pageable pageable = PageRequest.of(safePage, safeSize);
		return ResponseEntity.ok(ApiResponse.ok(resourceService.searchResources(subject, query, pageable)));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<ResourceDto>> getResourceById(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok(resourceService.getResourceById(id)));
	}

	@PostMapping("/{id}/unlock")
	public ResponseEntity<ApiResponse<ResourceUnlockResponse>> unlockResource(@PathVariable Long id) {
		ResourceUnlockResponse response = resourceService.unlockResource(id);
		return ResponseEntity.ok(ApiResponse.ok("Resource unlocked successfully", response));
	}

	@GetMapping("/{id}/download")
	public ResponseEntity<Resource> downloadResource(@PathVariable Long id) {
		ResourceService.DownloadPayload payload = resourceService.downloadResource(id);
		MediaType mediaType;
		try {
			mediaType = MediaType.parseMediaType(payload.contentType());
		} catch (Exception ex) {
			mediaType = MediaType.APPLICATION_OCTET_STREAM;
		}

		ContentDisposition disposition = ContentDisposition.attachment()
				.filename(payload.fileName(), StandardCharsets.UTF_8)
				.build();

		return ResponseEntity.ok()
				.contentType(mediaType)
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.body(payload.file());
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteResource(@PathVariable Long id) {
		resourceService.deleteResource(id);
		return ResponseEntity.noContent().build();
	}
}
