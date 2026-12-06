// Entite JPA LogframeHistory du module M2.
package com.ong.se.logframe.domain;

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

/**
 * Evenement append-only de l'historique M2. Le resultat est reference par son
 * identifiant brut (et non par une association JPA) afin que l'evenement
 * survive a la suppression d'un resultat brouillon.
 */
@Entity
@Table(name = "logframe_history")
public class LogframeHistory {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "logframe_id", nullable = false)
	private Logframe logframe;

	@Column(name = "result_id")
	private UUID resultId;

	@Column(nullable = false, length = 100)
	private String action;

	@Column(name = "status_from", length = 20)
	private String statusFrom;

	@Column(name = "status_to", length = 20)
	private String statusTo;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "actor_id")
	private User actor;

	@Column(columnDefinition = "TEXT")
	private String comment;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	protected LogframeHistory() {
	}

	public LogframeHistory(Logframe logframe, String action) {
		this.logframe = logframe;
		this.action = action;
	}

	@PrePersist
	void prePersist() {
		if (id == null) id = UUID.randomUUID();
		if (occurredAt == null) occurredAt = Instant.now();
	}

	public UUID getId() { return id; }
	public Logframe getLogframe() { return logframe; }
	public UUID getResultId() { return resultId; }
	public void setResultId(UUID resultId) { this.resultId = resultId; }
	public String getAction() { return action; }
	public void setAction(String action) { this.action = action; }
	public String getStatusFrom() { return statusFrom; }
	public void setStatusFrom(String statusFrom) { this.statusFrom = statusFrom; }
	public String getStatusTo() { return statusTo; }
	public void setStatusTo(String statusTo) { this.statusTo = statusTo; }
	public User getActor() { return actor; }
	public void setActor(User actor) { this.actor = actor; }
	public String getComment() { return comment; }
	public void setComment(String comment) { this.comment = comment; }
	public Instant getOccurredAt() { return occurredAt; }
}
