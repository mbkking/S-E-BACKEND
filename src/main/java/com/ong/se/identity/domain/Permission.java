// Classe Java Permission du backend S&E.
package com.ong.se.identity.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissions")
public class Permission {

	@Id
	private UUID id;

	@Column(nullable = false, length = 100)
	private String code;

	@Column(nullable = false, length = 50)
	private String resource;

	@Column(nullable = false, length = 50)
	private String action;

	@Column(length = 500)
	private String description;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Permission() {
	}

	public Permission(String code, String resource, String action, String description) {
		this.code = code;
		this.resource = resource;
		this.action = action;
		this.description = description;
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public UUID getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getResource() {
		return resource;
	}

	public String getAction() {
		return action;
	}

	public String getDescription() {
		return description;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
