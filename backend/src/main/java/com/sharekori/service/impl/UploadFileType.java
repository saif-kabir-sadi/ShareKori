package com.sharekori.service.impl;

import com.sharekori.exception.AppException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

enum UploadFileType {
	PDF("application/pdf"),
	DOC("application/msword"),
	DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
	PPT("application/vnd.ms-powerpoint"),
	PPTX("application/vnd.openxmlformats-officedocument.presentationml.presentation"),
	TEXT("text/plain"),
	MARKDOWN("text/markdown"),
	PNG("image/png"),
	JPEG("image/jpeg"),
	ZIP("application/zip");

	private static final byte[] PDF_HEADER = {'%', 'P', 'D', 'F', '-'};
	private static final byte[] PNG_HEADER = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
	private static final byte[] JPEG_HEADER = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
	private static final byte[] OFFICE_HEADER = {
			(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0, (byte) 0xa1, (byte) 0xb1, 0x1a, (byte) 0xe1
	};

	private final String contentType;

	UploadFileType(String contentType) {
		this.contentType = contentType;
	}

	static UploadFileType fromExtension(String extension) {
		return switch (extension) {
			case "pdf" -> PDF;
			case "doc" -> DOC;
			case "docx" -> DOCX;
			case "ppt" -> PPT;
			case "pptx" -> PPTX;
			case "txt" -> TEXT;
			case "md" -> MARKDOWN;
			case "png" -> PNG;
			case "jpg", "jpeg" -> JPEG;
			case "zip" -> ZIP;
			default -> throw AppException.badRequest("Unsupported file type: ." + extension
					+ ". Allowed: pdf, doc, docx, ppt, pptx, txt, md, png, jpg, jpeg, zip");
		};
	}

	String verifiedContentType(Path path, String extension) throws IOException {
		boolean matches = switch (this) {
			case PDF -> startsWith(path, PDF_HEADER);
			case PNG -> startsWith(path, PNG_HEADER);
			case JPEG -> startsWith(path, JPEG_HEADER);
			case DOC, PPT -> startsWith(path, OFFICE_HEADER);
			case DOCX -> matchesZip(path, "word/document.xml");
			case PPTX -> matchesZip(path, "ppt/presentation.xml");
			case ZIP -> matchesZip(path, null);
			case TEXT, MARKDOWN -> matchesText(path);
		};
		if (!matches) {
			throw AppException.badRequest("File content does not match ." + extension + " format");
		}
		return contentType;
	}

	private static boolean startsWith(Path path, byte[] header) throws IOException {
		try (InputStream input = Files.newInputStream(path)) {
			return Arrays.equals(input.readNBytes(header.length), header);
		}
	}

	private static boolean matchesZip(Path path, String document) throws IOException {
		try (ZipFile zip = new ZipFile(path.toFile(), Charset.forName("IBM437"))) {
			return document == null || (zip.getEntry("[Content_Types].xml") != null && zip.getEntry(document) != null);
		} catch (ZipException ex) {
			return false;
		}
	}

	private static boolean matchesText(Path path) throws IOException {
		boolean utf16 = startsWith(path, new byte[]{(byte) 0xff, (byte) 0xfe})
				|| startsWith(path, new byte[]{(byte) 0xfe, (byte) 0xff});
		Charset charset = utf16 ? StandardCharsets.UTF_16 : StandardCharsets.UTF_8;
		try (Reader reader = new InputStreamReader(Files.newInputStream(path), charset.newDecoder())) {
			char[] buffer = new char[4096];
			for (int count; (count = reader.read(buffer)) != -1; ) {
				for (int index = 0; index < count; index++) {
					char character = buffer[index];
					if (Character.isISOControl(character) && "\t\r\n\f".indexOf(character) < 0) {
						return false;
					}
				}
			}
			return true;
		} catch (CharacterCodingException ex) {
			return false;
		}
	}
}
