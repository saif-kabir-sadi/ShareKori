package com.sharekori.dto;

import com.sharekori.model.AccountStatus;
import com.sharekori.model.Role;
import com.sharekori.model.User;

import java.time.Instant;

public record UserDto(
		Long id,
		String username,
		String email,
		String fullName,
		String bio,
		Role role,
		int points,
		int warningCount,
		AccountStatus status,
		Instant createdAt
) {
	public static UserDto from(User user) {
		return new UserDto(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getFullName(),
				user.getBio(),
				user.getRole(),
				user.getPoints(),
				user.getWarningCount(),
				user.getStatus(),
				user.getCreatedAt()
		);
	}
}
