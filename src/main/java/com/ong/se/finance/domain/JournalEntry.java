// Entite JPA JournalEntry : ecriture comptable en partie double (M11, R5 a R7).
package com.ong.se.finance.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Une ecriture nait en brouillon ({@code DRAFT}), sans numero. A la validation ({@code POSTED})
 * elle recoit le numero suivant de son journal et devient immuable : la base refuse toute
 * modification ou suppression (declencheurs V79). On l'annule par une extourne.
 */
@Entity
@Table(name = "fin_journal_entries")
public class JournalEntry {

	public enum Status { DRAFT, POSTED }

	@Id private UUID id;
	@Column(name = "organization_id", nullable = false) private UUID organizationId;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "journal_id", nullable = false) private FinJournal journal;
	@Column(length = 40) private String number;
	@Column(name = "entry_date", nullable = false) private LocalDate entryDate;
	@Column(nullable = false, length = 255) private String label;
	@Column(nullable = false, length = 3) private String currency;
	@Column(name = "source_type", nullable = false, length = 30) private String sourceType = "MANUAL";
	@Column(name = "source_id") private UUID sourceId;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private Status status = Status.DRAFT;
	@Column(name = "reversal_of") private UUID reversalOf;
	@Column(name = "reversed_by") private UUID reversedBy;
	@Column(name = "document_ids", nullable = false, columnDefinition = "TEXT") private String documentIds = "[]";
	@Column(name = "created_by") private UUID createdBy;
	@Column(name = "created_at", nullable = false) private Instant createdAt;
	@Column(name = "posted_by") private UUID postedBy;
	@Column(name = "posted_at") private Instant postedAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version private long version;

	@OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("lineNo ASC")
	private List<JournalLine> lines = new ArrayList<>();

	protected JournalEntry() {}

	public JournalEntry(UUID organizationId, FinJournal journal, LocalDate entryDate, String label, String currency,
			UUID createdBy) {
		this.organizationId = organizationId;
		this.journal = journal;
		this.entryDate = entryDate;
		this.label = label;
		this.currency = currency;
		this.createdBy = createdBy;
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		updatedAt = now;
	}

	@PreUpdate void preUpdate() {
		if (status == Status.DRAFT) updatedAt = Instant.now();
	}

	/** Remplace les lignes d'un brouillon, renumerotees dans l'ordre. */
	public void replaceLines(List<JournalLine> newLines) {
		lines.clear();
		short number = 1;
		for (JournalLine line : newLines) {
			line.attach(this, number++);
			lines.add(line);
		}
	}

	public void post(String entryNumber, UUID userId) {
		this.number = entryNumber;
		this.status = Status.POSTED;
		this.postedBy = userId;
		this.postedAt = Instant.now();
	}

	public BigDecimal totalDebit() {
		return lines.stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public BigDecimal totalCredit() {
		return lines.stream().map(JournalLine::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public boolean isPosted() { return status == Status.POSTED; }

	public UUID getId() { return id; }
	public UUID getOrganizationId() { return organizationId; }
	public FinJournal getJournal() { return journal; }
	public void setJournal(FinJournal journal) { this.journal = journal; }
	public String getNumber() { return number; }
	public LocalDate getEntryDate() { return entryDate; }
	public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }
	public String getLabel() { return label; }
	public void setLabel(String label) { this.label = label; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public String getSourceType() { return sourceType; }
	public UUID getSourceId() { return sourceId; }
	public void setSource(String sourceType, UUID sourceId) { this.sourceType = sourceType; this.sourceId = sourceId; }
	public Status getStatus() { return status; }
	public UUID getReversalOf() { return reversalOf; }
	public void setReversalOf(UUID reversalOf) { this.reversalOf = reversalOf; }
	public UUID getReversedBy() { return reversedBy; }
	public void setReversedBy(UUID reversedBy) { this.reversedBy = reversedBy; }
	public String getDocumentIds() { return documentIds; }
	public void setDocumentIds(String documentIds) { this.documentIds = documentIds; }
	public UUID getCreatedBy() { return createdBy; }
	public Instant getCreatedAt() { return createdAt; }
	public UUID getPostedBy() { return postedBy; }
	public Instant getPostedAt() { return postedAt; }
	public long getVersion() { return version; }
	public List<JournalLine> getLines() { return lines; }
}
