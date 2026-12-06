// Entite JPA IndicatorHistory du module M3 : historique append-only des indicateurs.
package com.ong.se.indicator.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.identity.domain.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "indicator_history")
public class IndicatorHistory {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "indicator_id", nullable = false)
	private Indicator indicator;

	@Column(name = "realisation_id")
	private UUID realisationId;

	@Column(name = "target_id")
	private UUID targetId;

	@Column(nullable = false, length = 80)
	private String action;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "actor_id")
	private User actor;

	@Column(columnDefinition = "TEXT")
	private String details;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	protected IndicatorHistory() {
	}

	public IndicatorHistory(Indicator indicator, UUID realisationId, UUID targetId, String action, User actor,
			String details) {
		this.indicator = indicator;
		this.realisationId = realisationId;
		this.targetId = targetId;
		this.action = action;
		this.actor = actor;
		this.details = details;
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

	public UUID getId() { return id; }
	public Indicator getIndicator() { return indicator; }
	public UUID getRealisationId() { return realisationId; }
	public UUID getTargetId() { return targetId; }
	public String getAction() { return action; }
	public User getActor() { return actor; }
	public String getDetails() { return details; }
	public Instant getOccurredAt() { return occurredAt; }
}
