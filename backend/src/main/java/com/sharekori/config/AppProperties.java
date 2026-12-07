package com.sharekori.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
		Cors cors,
		Storage storage,
		Jwt jwt,
		Admin admin
) {
	public record Cors(List<String> allowedOrigins) {
	}

	public record Storage(String uploadDir) {
	}

	public record Jwt(String secret, long expirationMs) {
	}

	public record Admin(String username, String email, String password, String fullName) {
	}
}
