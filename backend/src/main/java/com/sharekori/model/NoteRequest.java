package com.sharekori.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(
		name = "note_requests",
		indexes = {
				@Index(name = "idx_note_requests_status_created", columnList = "status, created_at"),
				@Index(name = "idx_note_requests_requester", columnList = "requester_id")
		}
)
public class NoteRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "requester_id", nullable = false)
	private User requester;

	@Column(nullable = false, length = 150)
	private String title;

	@Column(length = 1000)
	private String description;

	@Column(nullable = false, length = 80)
	private String subject;

	@Column(nullable = false)
	private int bountyPoints = 10;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private NoteRequestStatus status = NoteRequestStatus.OPEN;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "fulfilled_resource_id")
	private Resource fulfilledResource;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "fulfilled_by_id")
	private User fulfilledBy;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	public NoteRequest() {
	}

	@PrePersist
	void onCreate() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getRequester() {
		return requester;
	}

	public void setRequester(User requester) {
		this.requester = requester;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(String subject) {
		this.subject = subject;
	}

	public int getBountyPoints() {
		return bountyPoints;
	}

	public void setBountyPoints(int bountyPoints) {
		this.bountyPoints = bountyPoints;
	}

	public NoteRequestStatus getStatus() {
		return status;
	}

	public void setStatus(NoteRequestStatus status) {
		this.status = status;
	}

	public Resource getFulfilledResource() {
		return fulfilledResource;
	}

	public void setFulfilledResource(Resource fulfilledResource) {
		this.fulfilledResource = fulfilledResource;
	}

	public User getFulfilledBy() {
		return fulfilledBy;
	}

	public void setFulfilledBy(User fulfilledBy) {
		this.fulfilledBy = fulfilledBy;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}
}
