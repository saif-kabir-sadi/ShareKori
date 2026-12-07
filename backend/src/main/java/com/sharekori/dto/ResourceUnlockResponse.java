package com.sharekori.dto;

public record ResourceUnlockResponse(
		Long resourceId,
		int pointsSpent,
		int remainingPoints,
		boolean unlocked
) {
}
