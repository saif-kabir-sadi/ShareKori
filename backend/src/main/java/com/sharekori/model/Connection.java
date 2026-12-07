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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
		name = "connections",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_connections_pair", columnNames = {"requester_id", "addressee_id"})
		},
		indexes = {
				@Index(name = "idx_connections_requester_status", columnList = "requester_id, status"),
				@Index(name = "idx_connections_addressee_status", columnList = "addressee_id, status")
		}
)
public class Connection {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "requester_id", nullable = false)
	private User requester;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "addressee_id", nullable = false)
	private User addressee;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ConnectionStatus status = ConnectionStatus.PENDING;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	public Connection() {
	}

	public Connection(User requester, User addressee, ConnectionStatus status) {
		this.requester = requester;
		this.addressee = addressee;
		this.status = status;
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

	public User getAddressee() {
		return addressee;
	}

	public void setAddressee(User addressee) {
		this.addressee = addressee;
	}

	public ConnectionStatus getStatus() {
		return status;
	}

	public void setStatus(ConnectionStatus status) {
		this.status = status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}
}
