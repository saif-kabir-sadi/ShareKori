package com.sharekori.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateNoteRequestDto(
		@NotBlank(message = "Title is required")
		@Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
		String title,

		@Size(max = 1000, message = "Description must not exceed 1000 characters")
		String description,

		@NotBlank(message = "Subject is required")
		@Size(max = 80, message = "Subject must not exceed 80 characters")
		String subject,

		@Min(value = 0, message = "Bounty points cannot be negative")
		@Max(value = 100, message = "Bounty points cannot exceed 100")
		int bountyPoints
) {
}
