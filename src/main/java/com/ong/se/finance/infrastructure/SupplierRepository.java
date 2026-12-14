// Repository JPA des fournisseurs (M11).
package com.ong.se.finance.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

	List<Supplier> findByOrganizationIdOrderByNameAsc(UUID organizationId);
}
