package com.sharekori.dto;

import com.sharekori.model.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
		@NotNull(message = "Account status is required")
		AccountStatus status
) {
}
