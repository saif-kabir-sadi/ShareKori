package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.UserProfileDto;
import com.sharekori.service.ConnectionService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final ConnectionService connectionService;

	public UserController(ConnectionService connectionService) {
		this.connectionService = connectionService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<UserProfileDto>>> discoverUsers(
			@RequestParam(required = false, name = "q") String query,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
		return ResponseEntity.ok(ApiResponse.ok(connectionService.discoverUsers(query, pageable)));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<UserProfileDto>> getUserProfile(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok(connectionService.getUserProfile(id)));
	}

	@GetMapping("/{id}/resources")
	public ResponseEntity<ApiResponse<PageResponse<ResourceDto>>> getUserResources(
			@PathVariable Long id,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "12") int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
		return ResponseEntity.ok(ApiResponse.ok(connectionService.getUserResources(id, pageable)));
	}
}
