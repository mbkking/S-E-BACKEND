// Entite JPA FinAccount : compte du plan comptable SYCEBNL d'une organisation (M11, lot 1).
package com.ong.se.finance.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_accounts")
public class FinAccount {

	/** Nature du compte : bilan (classes 1 a 5), charge (6), produit (7), special (8, 9). */
	public enum Kind { BALANCE_SHEET, EXPENSE, INCOME, SPECIAL }

	@Id private UUID id;
	@Column(name = "organization_id", nullable = false) private UUID organizationId;
	@Column(nullable = false, length = 20) private String number;
	@Column(nullable = false, length = 255) private String label;
	@Column(name = "account_class", nullable = false) private short accountClass;
	@Column(name = "parent_number", length = 20) private String parentNumber;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Kind kind;
	@Column(name = "is_reference", nullable = false) private boolean reference;
	@Column(nullable = false) private boolean active = true;
	@Column(name = "created_at", nullable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version private long version;

	protected FinAccount() {}

	public FinAccount(UUID organizationId, String number, String label, String parentNumber, boolean reference) {
		this.organizationId = organizationId;
		this.number = number;
		this.label = label;
		this.parentNumber = parentNumber;
		this.reference = reference;
		this.accountClass = classOf(number);
		this.kind = kindOf(this.accountClass);
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		updatedAt = now;
	}

	@PreUpdate void preUpdate() { updatedAt = Instant.now(); }

	/** Classe SYCEBNL : premier chiffre du numero. */
	public static short classOf(String number) {
		return (short) Character.digit(number.charAt(0), 10);
	}

	public static Kind kindOf(int accountClass) {
		if (accountClass <= 5) return Kind.BALANCE_SHEET;
		if (accountClass == 6) return Kind.EXPENSE;
		if (accountClass == 7) return Kind.INCOME;
		return Kind.SPECIAL;
	}

	public UUID getId() { return id; }
	public UUID getOrganizationId() { return organizationId; }
	public String getNumber() { return number; }
	public String getLabel() { return label; }
	public void setLabel(String label) { this.label = label; }
	public short getAccountClass() { return accountClass; }
	public String getParentNumber() { return parentNumber; }
	public Kind getKind() { return kind; }
	public boolean isReference() { return reference; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public long getVersion() { return version; }
}
