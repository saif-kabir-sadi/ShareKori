package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.CreateReportRequest;
import com.sharekori.dto.ReportDto;
import com.sharekori.dto.WarningDto;
import com.sharekori.service.ModerationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ModerationController {

	private final ModerationService moderationService;

	public ModerationController(ModerationService moderationService) {
		this.moderationService = moderationService;
	}

	@PostMapping("/resources/{id}/report")
	public ResponseEntity<ApiResponse<ReportDto>> reportResource(
			@PathVariable Long id,
			@Valid @RequestBody CreateReportRequest request
	) {
		ReportDto created = moderationService.reportResource(id, request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Resource reported for admin review", created));
	}

	@GetMapping("/warnings/me")
	public ResponseEntity<ApiResponse<List<WarningDto>>> getMyWarnings() {
		return ResponseEntity.ok(ApiResponse.ok(moderationService.getMyWarnings()));
	}

	@PatchMapping("/warnings/{id}/acknowledge")
	public ResponseEntity<ApiResponse<WarningDto>> acknowledgeWarning(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok("Warning acknowledged", moderationService.acknowledgeWarning(id)));
	}
}
