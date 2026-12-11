// DTO de la cloture M11 (lot 5) : immobilisations, cloture annuelle, etats de synthese.
package com.ong.se.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ClosingDtos {

	private ClosingDtos() {
	}

	public record AssetRequest(UUID projectId, @NotBlank @Size(max = 200) String label, @NotBlank @Size(max = 20) String accountNumber,
			@NotNull LocalDate acquisitionDate, @NotNull BigDecimal acquisitionValue, @Size(max = 3) String currency,
			@NotNull Integer usefulLifeMonths) {
	}

	public record AssetView(UUID id, UUID projectId, String label, String accountNumber, String depreciationAccountNumber,
			LocalDate acquisitionDate, BigDecimal acquisitionValue, String currency, int usefulLifeMonths,
			BigDecimal depreciated, BigDecimal netValue, Map<Integer, BigDecimal> dotations) {
	}

	public record DepreciationResult(int year, int assets, BigDecimal total, List<String> entries) {
	}

	/** Une rubrique d'etat : regroupement par compte a deux chiffres. */
	public record StatementLine(String code, String label, BigDecimal amount) {
	}

	/**
	 * Etats SYCEBNL simplifies d'une annee, dans une devise : bilan au 31 decembre et compte de
	 * resultat de l'annee. A faire valider par l'expert-comptable avant toute remise.
	 */
	public record Statements(int year, String currency, List<StatementLine> assets, List<StatementLine> liabilities,
			BigDecimal totalAssets, BigDecimal totalLiabilities, List<StatementLine> charges, List<StatementLine> resources,
			BigDecimal totalCharges, BigDecimal totalResources, BigDecimal result, boolean closed) {
	}

	public record FiscalYearView(int year, String status, UUID closedBy, Instant closedAt, String resultJson) {
	}
}
