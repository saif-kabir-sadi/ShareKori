package com.sharekori.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank(message = "Username is required")
		@Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
		@Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, and hyphens")
		String username,

		@NotBlank(message = "Email is required")
		@Email(message = "Invalid email format")
		@Size(max = 120, message = "Email must not exceed 120 characters")
		String email,

		@NotBlank(message = "Password is required")
		@Size(min = 6, max = 100, message = "Password must be at least 6 characters")
		String password,

		@NotBlank(message = "Full name is required")
		@Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
		String fullName,

		@Size(max = 300, message = "Bio must not exceed 300 characters")
		String bio
) {
}
