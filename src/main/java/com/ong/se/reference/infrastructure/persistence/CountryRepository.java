// Depot des pays du referentiel geographique.
package com.ong.se.reference.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Country;

public interface CountryRepository extends JpaRepository<Country, UUID> {

	Page<Country> findByActive(boolean active, Pageable pageable);
}
