// Entite JPA Supplier : fournisseur de l'organisation (M11).
package com.ong.se.finance.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_suppliers")
public class Supplier {

	@Id private UUID id;
	@Column(name = "organization_id", nullable = false) private UUID organizationId;
	@Column(nullable = false, length = 200) private String name;
	@Column(name = "tax_id", length = 50) private String taxId;
	@Column(length = 30) private String phone;
	@Column(length = 255) private String address;
	/** Sous-compte fournisseur (401x) ; a defaut le compte 401. */
	@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "account_id") private FinAccount account;
	@Column(nullable = false) private boolean active = true;
	@Column(name = "created_at", nullable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version private long version;

	protected Supplier() {}

	public Supplier(UUID organizationId, String name) {
		this.organizationId = organizationId;
		this.name = name;
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		updatedAt = now;
	}

	@PreUpdate void preUpdate() { updatedAt = Instant.now(); }

	public UUID getId() { return id; }
	public UUID getOrganizationId() { return organizationId; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getTaxId() { return taxId; }
	public void setTaxId(String taxId) { this.taxId = taxId; }
	public String getPhone() { return phone; }
	public void setPhone(String phone) { this.phone = phone; }
	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }
	public FinAccount getAccount() { return account; }
	public void setAccount(FinAccount account) { this.account = account; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
}
