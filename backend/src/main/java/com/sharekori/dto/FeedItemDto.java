package com.sharekori.dto;

import java.time.Instant;

public record FeedItemDto(
		String itemType,
		Instant createdAt,
		ResourceDto resource,
		NoteRequestDto noteRequest
) {
	public static FeedItemDto ofResource(ResourceDto resource) {
		return new FeedItemDto("RESOURCE", resource.createdAt(), resource, null);
	}

	public static FeedItemDto ofNoteRequest(NoteRequestDto noteRequest) {
		return new FeedItemDto("NOTE_REQUEST", noteRequest.createdAt(), null, noteRequest);
	}
}
