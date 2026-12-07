package com.sharekori.dto;

import com.sharekori.model.NoteRequest;
import com.sharekori.model.NoteRequestStatus;

import java.time.Instant;

public record NoteRequestDto(
		Long id,
		String title,
		String description,
		String subject,
		int bountyPoints,
		NoteRequestStatus status,
		Instant createdAt,
		Long requesterId,
		String requesterUsername,
		String requesterFullName,
		Long fulfilledResourceId,
		String fulfilledResourceTitle,
		Long fulfilledById,
		String fulfilledByUsername
) {
	public static NoteRequestDto from(NoteRequest nr) {
		return new NoteRequestDto(
				nr.getId(),
				nr.getTitle(),
				nr.getDescription(),
				nr.getSubject(),
				nr.getBountyPoints(),
				nr.getStatus(),
				nr.getCreatedAt(),
				nr.getRequester().getId(),
				nr.getRequester().getUsername(),
				nr.getRequester().getFullName(),
				nr.getFulfilledResource() != null ? nr.getFulfilledResource().getId() : null,
				nr.getFulfilledResource() != null ? nr.getFulfilledResource().getTitle() : null,
				nr.getFulfilledBy() != null ? nr.getFulfilledBy().getId() : null,
				nr.getFulfilledBy() != null ? nr.getFulfilledBy().getUsername() : null
		);
	}
}
