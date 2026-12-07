package com.sharekori.dto;

import com.sharekori.model.Role;
import com.sharekori.model.User;

import java.time.Instant;

public record UserProfileDto(
		Long id,
		String username,
		String fullName,
		String bio,
		Role role,
		int points,
		Instant createdAt,
		String connectionStatus,
		Long connectionId
) {
	public static UserProfileDto from(User user, String connectionStatus, Long connectionId) {
		return new UserProfileDto(
				user.getId(),
				user.getUsername(),
				user.getFullName(),
				user.getBio(),
				user.getRole(),
				user.getPoints(),
				user.getCreatedAt(),
				connectionStatus,
				connectionId
		);
	}
}
