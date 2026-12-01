// Classe Java AuditEventRepository du backend S&E.
package com.ong.se.audit.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.audit.domain.AuditEvent;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent> {

	List<AuditEvent> findAllByOrderByOccurredAtDesc();

	List<AuditEvent> findByAction(String action);

	long countByAction(String action);
}
