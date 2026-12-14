// Repository JPA du plan de comptes (M11).
package com.ong.se.finance.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.FinAccount;

public interface FinAccountRepository extends JpaRepository<FinAccount, UUID> {

	List<FinAccount> findByOrganizationIdOrderByNumberAsc(UUID organizationId);

	Optional<FinAccount> findByOrganizationIdAndNumber(UUID organizationId, String number);
}
