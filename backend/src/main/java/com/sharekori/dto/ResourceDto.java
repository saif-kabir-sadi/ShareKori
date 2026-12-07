package com.sharekori.dto;

import com.sharekori.model.Resource;
import com.sharekori.model.ResourceStatus;

import java.time.Instant;

public record ResourceDto(
		Long id,
		String title,
		String description,
		String subject,
		String tags,
		String fileName,
		String fileType,
		long fileSize,
		int pointCost,
		long downloadCount,
		ResourceStatus status,
		Instant createdAt,
		Long uploaderId,
		String uploaderUsername,
		String uploaderFullName,
		boolean unlockedByCurrentUser
) {
	public static ResourceDto from(Resource resource, boolean unlockedByCurrentUser) {
		return new ResourceDto(
				resource.getId(),
				resource.getTitle(),
				resource.getDescription(),
				resource.getSubject(),
				resource.getTags(),
				resource.getFileName(),
				resource.getFileType(),
				resource.getFileSize(),
				resource.getPointCost(),
				resource.getDownloadCount(),
				resource.getStatus(),
				resource.getCreatedAt(),
				resource.getUploader().getId(),
				resource.getUploader().getUsername(),
				resource.getUploader().getFullName(),
				unlockedByCurrentUser
		);
	}
}
