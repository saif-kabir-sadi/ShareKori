package com.sharekori.controller;

import com.sharekori.dto.ApiResponse;
import com.sharekori.dto.AuthResponse;
import com.sharekori.dto.LoginRequest;
import com.sharekori.dto.RegisterRequest;
import com.sharekori.dto.UserDto;
import com.sharekori.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
		AuthResponse response = authService.register(request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Registration successful! You received 50 starter points.", response));
	}

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
		AuthResponse response = authService.login(request);
		return ResponseEntity.ok(ApiResponse.ok("Login successful", response));
	}

	@GetMapping("/me")
	public ResponseEntity<ApiResponse<UserDto>> me() {
		return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser()));
	}
}
