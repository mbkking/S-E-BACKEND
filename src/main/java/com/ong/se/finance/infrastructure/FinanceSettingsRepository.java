// Repository JPA des parametres financiers (M11).
package com.ong.se.finance.infrastructure;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.FinanceSettings;

public interface FinanceSettingsRepository extends JpaRepository<FinanceSettings, UUID> {
}
