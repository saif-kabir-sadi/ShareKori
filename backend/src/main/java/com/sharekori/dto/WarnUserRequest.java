package com.sharekori.dto;

import com.sharekori.model.WarningSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WarnUserRequest(
		@NotBlank(message = "Warning reason is required")
		@Size(min = 5, max = 500, message = "Reason must be between 5 and 500 characters")
		String reason,

		@NotNull(message = "Severity is required")
		WarningSeverity severity,

		Long resourceId,

		boolean hideResource
) {
}
