package com.sharekori.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
		Cors cors,
		Storage storage
) {
	public record Cors(List<String> allowedOrigins) {
	}

	public record Storage(String uploadDir) {
	}
}
