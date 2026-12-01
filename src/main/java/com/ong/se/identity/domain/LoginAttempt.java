// Classe Java LoginAttempt du backend S&E.
package com.ong.se.identity.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "login_attempts")
public class LoginAttempt {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private User user;

	@Column(name = "identifier_hash", nullable = false, length = 64)
	private String identifierHash;

	@Column(length = 45)
	private String ip;

	@Column(name = "user_agent", length = 500)
	private String userAgent;

	@Column(nullable = false)
	private boolean successful;

	@Column(name = "failure_reason", length = 100)
	private String failureReason;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	protected LoginAttempt() {
	}

	public LoginAttempt(User user, String identifierHash, String ip, String userAgent,
			boolean successful, String failureReason) {
		this.user = user;
		this.identifierHash = identifierHash;
		this.ip = ip;
		this.userAgent = userAgent;
		this.successful = successful;
		this.failureReason = failureReason;
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (occurredAt == null) {
			occurredAt = Instant.now();
		}
	}

	public UUID getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getIdentifierHash() {
		return identifierHash;
	}

	public String getIp() {
		return ip;
	}

	public String getUserAgent() {
		return userAgent;
	}

	public boolean isSuccessful() {
		return successful;
	}

	public String getFailureReason() {
		return failureReason;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}
}
