package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.PointTransactionDto;
import com.sharekori.service.PointService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/points")
public class PointController {

	private final PointService pointService;

	public PointController(PointService pointService) {
		this.pointService = pointService;
	}

	@GetMapping("/history")
	public ResponseEntity<ApiResponse<PageResponse<PointTransactionDto>>> getHistory(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size
	) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), 100);
		Pageable pageable = PageRequest.of(safePage, safeSize);
		return ResponseEntity.ok(ApiResponse.ok(pointService.getMyHistory(pageable)));
	}
}
