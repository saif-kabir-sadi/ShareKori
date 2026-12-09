package com.sharekori.dto;

public record AdminDashboardDto(
		long totalUsers,
		long activeResources,
		long totalResources,
		long pendingReports,
		long totalDownloads
) {
}
