package com.sharekori.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
		name = "resource_access",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_resource_access_user_resource", columnNames = {"user_id", "resource_id"})
		},
		indexes = {
				@Index(name = "idx_resource_access_user", columnList = "user_id"),
				@Index(name = "idx_resource_access_resource", columnList = "resource_id")
		}
)
public class ResourceAccess {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "resource_id", nullable = false)
	private Resource resource;

	@Column(nullable = false)
	private int pointsSpent;

	@Column(nullable = false, updatable = false)
	private Instant unlockedAt;

	public ResourceAccess() {
	}

	public ResourceAccess(User user, Resource resource, int pointsSpent) {
		this.user = user;
		this.resource = resource;
		this.pointsSpent = pointsSpent;
	}

	@PrePersist
	void onCreate() {
		if (unlockedAt == null) {
			unlockedAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Resource getResource() {
		return resource;
	}

	public void setResource(Resource resource) {
		this.resource = resource;
	}

	public int getPointsSpent() {
		return pointsSpent;
	}

	public void setPointsSpent(int pointsSpent) {
		this.pointsSpent = pointsSpent;
	}

	public Instant getUnlockedAt() {
		return unlockedAt;
	}

	public void setUnlockedAt(Instant unlockedAt) {
		this.unlockedAt = unlockedAt;
	}
}
