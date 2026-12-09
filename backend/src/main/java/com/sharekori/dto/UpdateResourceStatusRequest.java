package com.sharekori.dto;

import com.sharekori.model.ResourceStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateResourceStatusRequest(
		@NotNull(message = "Resource status is required")
		ResourceStatus status
) {
}
