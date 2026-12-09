package com.sharekori.controller;

import com.sharekori.dto.AdminDashboardDto;
import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ReportDto;
import com.sharekori.dto.ResolveReportRequest;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.UpdateResourceStatusRequest;
import com.sharekori.dto.UpdateUserStatusRequest;
import com.sharekori.dto.UserDto;
import com.sharekori.dto.WarnUserRequest;
import com.sharekori.dto.WarningDto;
import com.sharekori.model.ReportStatus;
import com.sharekori.model.ResourceStatus;
import com.sharekori.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

	private final AdminService adminService;

	public AdminController(AdminService adminService) {
		this.adminService = adminService;
	}

	@GetMapping("/dashboard")
	public ResponseEntity<ApiResponse<AdminDashboardDto>> getDashboard() {
		return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboardStats()));
	}

	@GetMapping("/users")
	public ResponseEntity<ApiResponse<PageResponse<UserDto>>> listUsers(
			@RequestParam(required = false, name = "q") String query,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
		return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(query, pageable)));
	}

	@PatchMapping("/users/{id}/status")
	public ResponseEntity<ApiResponse<UserDto>> updateUserStatus(
			@PathVariable Long id,
			@Valid @RequestBody UpdateUserStatusRequest request
	) {
		return ResponseEntity.ok(ApiResponse.ok("User status updated", adminService.updateUserStatus(id, request)));
	}

	@PostMapping("/users/{id}/warn")
	public ResponseEntity<ApiResponse<WarningDto>> warnUser(
			@PathVariable Long id,
			@Valid @RequestBody WarnUserRequest request
	) {
		return ResponseEntity.ok(ApiResponse.ok("Warning issued to user", adminService.warnUser(id, request)));
	}

	@GetMapping("/resources")
	public ResponseEntity<ApiResponse<PageResponse<ResourceDto>>> listResources(
			@RequestParam(required = false) ResourceStatus status,
			@RequestParam(required = false, name = "q") String query,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
		return ResponseEntity.ok(ApiResponse.ok(adminService.listResources(status, query, pageable)));
	}

	@PatchMapping("/resources/{id}/status")
	public ResponseEntity<ApiResponse<ResourceDto>> updateResourceStatus(
			@PathVariable Long id,
			@Valid @RequestBody UpdateResourceStatusRequest request
	) {
		return ResponseEntity.ok(ApiResponse.ok("Resource status updated", adminService.updateResourceStatus(id, request)));
	}

	@GetMapping("/reports")
	public ResponseEntity<ApiResponse<PageResponse<ReportDto>>> listReports(
			@RequestParam(required = false) ReportStatus status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
		return ResponseEntity.ok(ApiResponse.ok(adminService.listReports(status, pageable)));
	}

	@PatchMapping("/reports/{id}")
	public ResponseEntity<ApiResponse<ReportDto>> resolveReport(
			@PathVariable Long id,
			@Valid @RequestBody ResolveReportRequest request
	) {
		return ResponseEntity.ok(ApiResponse.ok("Report updated", adminService.resolveReport(id, request)));
	}
}
