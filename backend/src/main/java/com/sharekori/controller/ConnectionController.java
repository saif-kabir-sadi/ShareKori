package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.ConnectionDto;
import com.sharekori.service.ConnectionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/connections")
public class ConnectionController {

	private final ConnectionService connectionService;

	public ConnectionController(ConnectionService connectionService) {
		this.connectionService = connectionService;
	}

	@PostMapping("/request/{userId}")
	public ResponseEntity<ApiResponse<ConnectionDto>> sendRequest(@PathVariable Long userId) {
		ConnectionDto created = connectionService.sendRequest(userId);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Connection request sent", created));
	}

	@PatchMapping("/{id}/accept")
	public ResponseEntity<ApiResponse<ConnectionDto>> acceptRequest(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok("Connection accepted", connectionService.acceptRequest(id)));
	}

	@PatchMapping("/{id}/reject")
	public ResponseEntity<ApiResponse<ConnectionDto>> rejectRequest(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok("Connection rejected", connectionService.rejectRequest(id)));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> removeConnection(@PathVariable Long id) {
		connectionService.removeConnection(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<ConnectionDto>>> getMyConnections() {
		return ResponseEntity.ok(ApiResponse.ok(connectionService.getMyConnections()));
	}

	@GetMapping("/pending")
	public ResponseEntity<ApiResponse<List<ConnectionDto>>> getPendingRequests() {
		return ResponseEntity.ok(ApiResponse.ok(connectionService.getPendingRequests()));
	}
}
