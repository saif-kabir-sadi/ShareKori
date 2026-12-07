package com.sharekori.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

	StoredFile store(MultipartFile file);

	Resource loadAsResource(String storedFileName);

	void deleteIfExists(String storedFileName);

	record StoredFile(
			String originalFileName,
			String storedFileName,
			String contentType,
			long size
	) {
	}
}
