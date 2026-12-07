package com.sharekori.dto;

import com.sharekori.model.PointTransaction;
import com.sharekori.model.PointTransactionType;

import java.time.Instant;

public record PointTransactionDto(
		Long id,
		int amount,
		PointTransactionType type,
		Long referenceId,
		String description,
		Instant createdAt
) {
	public static PointTransactionDto from(PointTransaction tx) {
		return new PointTransactionDto(
				tx.getId(),
				tx.getAmount(),
				tx.getType(),
				tx.getReferenceId(),
				tx.getDescription(),
				tx.getCreatedAt()
		);
	}
}
