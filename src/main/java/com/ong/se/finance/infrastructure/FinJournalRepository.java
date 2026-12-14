// Repository JPA des journaux comptables (M11).
package com.ong.se.finance.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.finance.domain.FinJournal;

import jakarta.persistence.LockModeType;

public interface FinJournalRepository extends JpaRepository<FinJournal, UUID> {

	List<FinJournal> findByOrganizationIdOrderByCodeAsc(UUID organizationId);

	Optional<FinJournal> findByOrganizationIdAndCode(UUID organizationId, String code);

	/** Verrou d'ecriture : deux validations simultanees ne prennent jamais le meme numero (R5). */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select j from FinJournal j where j.id = :id")
	Optional<FinJournal> lockById(@Param("id") UUID id);
}
