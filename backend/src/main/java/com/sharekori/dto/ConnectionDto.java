package com.sharekori.dto;

import com.sharekori.model.Connection;
import com.sharekori.model.ConnectionStatus;

import java.time.Instant;

public record ConnectionDto(
		Long id,
		Long requesterId,
		String requesterUsername,
		String requesterFullName,
		Long addresseeId,
		String addresseeUsername,
		String addresseeFullName,
		ConnectionStatus status,
		Instant createdAt
) {
	public static ConnectionDto from(Connection connection) {
		return new ConnectionDto(
				connection.getId(),
				connection.getRequester().getId(),
				connection.getRequester().getUsername(),
				connection.getRequester().getFullName(),
				connection.getAddressee().getId(),
				connection.getAddressee().getUsername(),
				connection.getAddressee().getFullName(),
				connection.getStatus(),
				connection.getCreatedAt()
		);
	}
}
