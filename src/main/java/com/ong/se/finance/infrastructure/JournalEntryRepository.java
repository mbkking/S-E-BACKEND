// Repository JPA des ecritures comptables (M11).
package com.ong.se.finance.infrastructure;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.finance.domain.JournalEntry;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID>, JpaSpecificationExecutor<JournalEntry> {

	@Query("select count(e) from JournalEntry e where e.organizationId = :org and e.status = com.ong.se.finance.domain.JournalEntry.Status.DRAFT "
			+ "and e.entryDate between :from and :to")
	long countDrafts(@Param("org") UUID organizationId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
