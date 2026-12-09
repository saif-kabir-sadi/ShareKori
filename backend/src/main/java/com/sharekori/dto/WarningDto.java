package com.sharekori.dto;

import com.sharekori.model.Warning;
import com.sharekori.model.WarningSeverity;

import java.time.Instant;

public record WarningDto(
		Long id,
		Long userId,
		String username,
		Long adminId,
		String adminUsername,
		Long resourceId,
		String resourceTitle,
		String reason,
		WarningSeverity severity,
		boolean acknowledged,
		Instant createdAt
) {
	public static WarningDto from(Warning warning) {
		return new WarningDto(
				warning.getId(),
				warning.getUser().getId(),
				warning.getUser().getUsername(),
				warning.getAdmin().getId(),
				warning.getAdmin().getUsername(),
				warning.getResource() != null ? warning.getResource().getId() : null,
				warning.getResource() != null ? warning.getResource().getTitle() : null,
				warning.getReason(),
				warning.getSeverity(),
				warning.isAcknowledged(),
				warning.getCreatedAt()
		);
	}
}
