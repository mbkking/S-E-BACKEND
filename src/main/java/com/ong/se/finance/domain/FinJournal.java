// Entite JPA FinJournal : journal comptable (achats, banque, caisse, operations diverses) - M11.
package com.ong.se.finance.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_journals")
public class FinJournal {

	public enum Type { PURCHASES, BANK, CASH, MISC }

	@Id private UUID id;
	@Column(name = "organization_id", nullable = false) private UUID organizationId;
	@Column(nullable = false, length = 10) private String code;
	@Column(nullable = false, length = 100) private String label;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Type type;
	@Column(name = "treasury_account_id") private UUID treasuryAccountId;
	@Column(name = "next_number", nullable = false) private int nextNumber = 1;
	@Column(nullable = false) private boolean active = true;
	@Column(name = "created_at", nullable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version private long version;

	protected FinJournal() {}

	public FinJournal(UUID organizationId, String code, String label, Type type) {
		this.organizationId = organizationId;
		this.code = code;
		this.label = label;
		this.type = type;
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		updatedAt = now;
	}

	@PreUpdate void preUpdate() { updatedAt = Instant.now(); }

	/** Numero suivant du journal (R5 : continu, sans trou) ; a appeler sous verrou. */
	public int takeNextNumber() {
		return nextNumber++;
	}

	public UUID getId() { return id; }
	public UUID getOrganizationId() { return organizationId; }
	public String getCode() { return code; }
	public String getLabel() { return label; }
	public void setLabel(String label) { this.label = label; }
	public Type getType() { return type; }
	public UUID getTreasuryAccountId() { return treasuryAccountId; }
	public void setTreasuryAccountId(UUID treasuryAccountId) { this.treasuryAccountId = treasuryAccountId; }
	public int getNextNumber() { return nextNumber; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
}
