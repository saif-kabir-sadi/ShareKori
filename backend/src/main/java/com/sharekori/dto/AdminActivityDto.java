package com.sharekori.dto;

import com.sharekori.model.Report;
import com.sharekori.model.Warning;

import java.time.Instant;

public record AdminActivityDto(
		Long id,
		Type type,
		String actorUsername,
		String target,
		Instant createdAt
) {
	public enum Type {
		RESOURCE_REPORTED,
		USER_WARNED
	}

	public static AdminActivityDto from(Report report) {
		return new AdminActivityDto(
				report.getId(),
				Type.RESOURCE_REPORTED,
				report.getReporter().getUsername(),
				report.getResource().getTitle(),
				report.getCreatedAt()
		);
	}

	public static AdminActivityDto from(Warning warning) {
		return new AdminActivityDto(
				warning.getId(),
				Type.USER_WARNED,
				warning.getAdmin().getUsername(),
				warning.getUser().getUsername(),
				warning.getCreatedAt()
		);
	}
}
