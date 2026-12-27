package com.sharekori.service.impl;

import com.sharekori.config.AppProperties;
import com.sharekori.exception.AppException;
import com.sharekori.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

	private static final Logger log = LoggerFactory.getLogger(FileStorageServiceImpl.class);

	private static final long MAX_FILE_SIZE_BYTES = 25L * 1024 * 1024;

	private final Path uploadRoot;

	public FileStorageServiceImpl(AppProperties appProperties) {
		this.uploadRoot = Paths.get(appProperties.storage().uploadDir()).toAbsolutePath().normalize();
		try {
			Files.createDirectories(this.uploadRoot);
		} catch (IOException ex) {
			throw new IllegalStateException("Could not initialize upload directory", ex);
		}
	}

	@Override
	public StoredFile store(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw AppException.badRequest("Uploaded file must not be empty");
		}
		if (file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw AppException.badRequest("File size exceeds 25MB limit");
		}

		String rawName = file.getOriginalFilename();
		String cleanName = rawName == null ? "" : StringUtils.getFilename(rawName.replace('\\', '/'));
		if (cleanName.isBlank() || cleanName.contains("..") || cleanName.length() > 255
				|| cleanName.chars().anyMatch(Character::isISOControl)) {
			throw AppException.badRequest("Invalid file name");
		}

		String extension = extractExtension(cleanName);
		UploadFileType type = UploadFileType.fromExtension(extension);

		String storedName = UUID.randomUUID() + "." + extension;
		Path targetPath = resolveSafePath(storedName);

		try {
			try (InputStream in = file.getInputStream()) {
				Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
			}
			String contentType = type.verifiedContentType(targetPath, extension);
			return new StoredFile(cleanName, storedName, contentType, file.getSize());
		} catch (IOException ex) {
			deleteIfExists(storedName);
			throw new IllegalStateException("Failed to store uploaded file", ex);
		} catch (RuntimeException ex) {
			deleteIfExists(storedName);
			throw ex;
		}
	}

	@Override
	public Resource loadAsResource(String storedFileName) {
		Path filePath = resolveSafePath(storedFileName);
		try {
			Resource resource = new UrlResource(filePath.toUri());
			if (!resource.exists() || !resource.isReadable()) {
				throw AppException.notFound("Stored file not found");
			}
			return resource;
		} catch (MalformedURLException ex) {
			throw AppException.notFound("Stored file not found");
		}
	}

	@Override
	public void deleteIfExists(String storedFileName) {
		if (storedFileName == null || storedFileName.isBlank()) {
			return;
		}
		try {
			Files.deleteIfExists(resolveSafePath(storedFileName));
		} catch (IOException ex) {
			log.warn("Could not delete stored resource file {}", storedFileName, ex);
		}
	}

	private Path resolveSafePath(String fileName) {
		Path resolved = uploadRoot.resolve(fileName).normalize();
		if (!resolved.startsWith(uploadRoot)) {
			throw AppException.badRequest("Invalid storage path");
		}
		return resolved;
	}

	private String extractExtension(String fileName) {
		int dotIdx = fileName.lastIndexOf('.');
		if (dotIdx < 0 || dotIdx == fileName.length() - 1) {
			throw AppException.badRequest("File must have a valid extension");
		}
		return fileName.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
	}
}
