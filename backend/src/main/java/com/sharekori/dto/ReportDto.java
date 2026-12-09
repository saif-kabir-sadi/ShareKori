package com.sharekori.dto;

import com.sharekori.model.Report;
import com.sharekori.model.ReportStatus;

import java.time.Instant;

public record ReportDto(
		Long id,
		Long reporterId,
		String reporterUsername,
		Long resourceId,
		String resourceTitle,
		Long uploaderId,
		String uploaderUsername,
		String reason,
		ReportStatus status,
		Instant createdAt
) {
	public static ReportDto from(Report report) {
		return new ReportDto(
				report.getId(),
				report.getReporter().getId(),
				report.getReporter().getUsername(),
				report.getResource().getId(),
				report.getResource().getTitle(),
				report.getResource().getUploader().getId(),
				report.getResource().getUploader().getUsername(),
				report.getReason(),
				report.getStatus(),
				report.getCreatedAt()
		);
	}
}
