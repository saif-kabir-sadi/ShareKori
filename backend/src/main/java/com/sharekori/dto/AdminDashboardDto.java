package com.sharekori.dto;

import java.util.List;

public record AdminDashboardDto(
		long totalUsers,
		long activeResources,
		long totalResources,
		long pendingReports,
		long totalDownloads,
		List<AdminActivityDto> recentActivity
) {
}
