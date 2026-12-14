// Entite JPA FiscalPeriod : mois comptable ouvert ou cloture (M11, R7).
package com.ong.se.finance.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_fiscal_periods")
public class FiscalPeriod {

	public enum Status { OPEN, CLOSED }

	@Id private UUID id;
	@Column(name = "organization_id", nullable = false) private UUID organizationId;
	@Column(nullable = false) private short year;
	@Column(nullable = false) private short month;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private Status status = Status.OPEN;
	@Column(name = "closed_at") private Instant closedAt;
	@Column(name = "closed_by") private UUID closedBy;
	@Column(name = "created_at", nullable = false) private Instant createdAt;
	@Version private long version;

	protected FiscalPeriod() {}

	public FiscalPeriod(UUID organizationId, int year, int month) {
		this.organizationId = organizationId;
		this.year = (short) year;
		this.month = (short) month;
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		if (createdAt == null) createdAt = Instant.now();
	}

	public void close(UUID userId) {
		this.status = Status.CLOSED;
		this.closedAt = Instant.now();
		this.closedBy = userId;
	}

	public boolean isOpen() { return status == Status.OPEN; }
	public UUID getId() { return id; }
	public UUID getOrganizationId() { return organizationId; }
	public int getYear() { return year; }
	public int getMonth() { return month; }
	public Status getStatus() { return status; }
	public Instant getClosedAt() { return closedAt; }
	public UUID getClosedBy() { return closedBy; }
}
