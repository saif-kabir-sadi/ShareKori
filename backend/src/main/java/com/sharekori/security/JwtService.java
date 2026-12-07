package com.sharekori.security;

import com.sharekori.config.AppProperties;
import com.sharekori.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;

@Service
public class JwtService {

	private final SecretKey signingKey;
	private final long expirationMs;

	public JwtService(AppProperties appProperties) {
		this.signingKey = buildKey(appProperties.jwt().secret());
		this.expirationMs = appProperties.jwt().expirationMs();
	}

	public String generateToken(User user) {
		Date now = new Date();
		Date expiry = new Date(now.getTime() + expirationMs);
		return Jwts.builder()
				.subject(user.getUsername())
				.claim("uid", user.getId())
				.claim("role", user.getRole().name())
				.issuedAt(now)
				.expiration(expiry)
				.signWith(signingKey)
				.compact();
	}

	public String extractUsername(String token) {
		return parseClaims(token).getSubject();
	}

	public boolean isTokenValid(String token, String expectedUsername) {
		try {
			Claims claims = parseClaims(token);
			return claims.getSubject().equalsIgnoreCase(expectedUsername)
					&& claims.getExpiration().after(new Date());
		} catch (JwtException | IllegalArgumentException ex) {
			return false;
		}
	}

	private Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}

	private static SecretKey buildKey(String secret) {
		byte[] rawBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (rawBytes.length >= 32) {
			return Keys.hmacShaKeyFor(rawBytes);
		}
		try {
			byte[] hashed = MessageDigest.getInstance("SHA-256").digest(rawBytes);
			return Keys.hmacShaKeyFor(hashed);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 unavailable", ex);
		}
	}
}
