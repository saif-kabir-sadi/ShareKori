package com.sharekori.service;

import com.sharekori.dto.PageResponse;
import com.sharekori.dto.ResourceDto;
import com.sharekori.dto.ResourceUnlockResponse;
import com.sharekori.model.ResourceStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface ResourceService {

	ResourceDto uploadResource(
			MultipartFile file,
			String title,
			String description,
			String subject,
			String tags,
			int pointCost
	);

	PageResponse<ResourceDto> searchResources(String subject, String query, Pageable pageable);

	ResourceDto getResourceById(Long id);

	ResourceUnlockResponse unlockResource(Long id);

	DownloadPayload downloadResource(Long id);

	ResourceDto updateResourceStatus(Long id, ResourceStatus status);

	void deleteResource(Long id);

	record DownloadPayload(
			org.springframework.core.io.Resource file,
			String fileName,
			String contentType
	) {
	}
}
