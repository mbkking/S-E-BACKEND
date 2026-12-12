// Parametres financiers, fournisseurs et execution budgetaire (M11, lot 2).
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.finance.api.dto.ExpenseDtos.SettingsRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.SettingsView;
import com.ong.se.finance.api.dto.ExpenseDtos.SupplierRequest;
import com.ong.se.finance.api.dto.ExpenseDtos.SupplierView;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinanceSettings;
import com.ong.se.finance.domain.Supplier;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinanceSettingsRepository;
import com.ong.se.finance.infrastructure.SupplierRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

@Service
public class FinanceReferenceService {

	private final FinanceSettingsRepository settingsRepository;
	private final SupplierRepository supplierRepository;
	private final FinAccountRepository accountRepository;
	private final UserRepository userRepository;
	private final BudgetAvailability availability;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public FinanceReferenceService(FinanceSettingsRepository settingsRepository, SupplierRepository supplierRepository,
			FinAccountRepository accountRepository, UserRepository userRepository, BudgetAvailability availability,
			ScopeGuard scopeGuard, AuditService auditService) {
		this.settingsRepository = settingsRepository;
		this.supplierRepository = supplierRepository;
		this.accountRepository = accountRepository;
		this.userRepository = userRepository;
		this.availability = availability;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	// Parametres ------------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public SettingsView settings(AuthenticatedUser user) {
		UUID org = organizationOf(user);
		return toView(settingsRepository.findById(org).orElseGet(() -> new FinanceSettings(org)));
	}

	@Transactional
	public SettingsView updateSettings(AuthenticatedUser user, SettingsRequest request, String ip, String ua) {
		UUID org = organizationOf(user);
		FinanceSettings settings = settingsRepository.findById(org).orElseGet(() -> new FinanceSettings(org));
		if (request.pettyExpenseCeiling() != null) settings.setPettyExpenseCeiling(positive(request.pettyExpenseCeiling(), "pettyExpenseCeiling"));
		if (request.quotesRequiredAbove() != null) settings.setQuotesRequiredAbove(positive(request.quotesRequiredAbove(), "quotesRequiredAbove"));
		if (request.quotesRequiredCount() != null) settings.setQuotesRequiredCount(range(request.quotesRequiredCount(), 1, 10, "quotesRequiredCount"));
		if (request.invoiceGapTolerancePercent() != null) {
			BigDecimal value = request.invoiceGapTolerancePercent();
			if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(50)) > 0) throw new ValidationException("invoiceGapTolerancePercent", "entre 0 et 50");
			settings.setInvoiceGapTolerancePercent(value);
		}
		if (request.pettyJustificationDays() != null) settings.setPettyJustificationDays(range(request.pettyJustificationDays(), 1, 60, "pettyJustificationDays"));
		if (request.advanceJustificationDays() != null) settings.setAdvanceJustificationDays(range(request.advanceJustificationDays(), 1, 90, "advanceJustificationDays"));
		if (request.cpEndorsementRequired() != null) settings.setCpEndorsementRequired(request.cpEndorsementRequired());
		// Une petite dépense se paie sans devis : son plafond ne peut pas atteindre le seuil de
		// mise en concurrence, sinon on contournerait les devis exigés.
		if (settings.getPettyExpenseCeiling().compareTo(settings.getQuotesRequiredAbove()) >= 0) {
			throw new ValidationException("pettyExpenseCeiling", "Le plafond d'une petite dépense ("
					+ settings.getPettyExpenseCeiling().toPlainString()
					+ ") doit rester inférieur au seuil de mise en concurrence ("
					+ settings.getQuotesRequiredAbove().toPlainString() + ").");
		}
		settingsRepository.save(settings);
		audit(user, "FINANCE_SETTINGS_UPDATED", "FinanceSettings", org, ip, ua);
		return toView(settings);
	}

	// Fournisseurs ----------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<SupplierView> suppliers(AuthenticatedUser user) {
		return supplierRepository.findByOrganizationIdOrderByNameAsc(organizationOf(user)).stream().map(FinanceReferenceService::toView).toList();
	}

	@Transactional
	public SupplierView createSupplier(AuthenticatedUser user, SupplierRequest request, String ip, String ua) {
		UUID org = organizationOf(user);
		if (request.name() == null || request.name().isBlank()) throw new ValidationException("name", "requis");
		Supplier supplier = new Supplier(org, request.name().trim());
		apply(org, supplier, request);
		supplierRepository.save(supplier);
		audit(user, "SUPPLIER_CREATED", "Supplier", supplier.getId(), ip, ua);
		return toView(supplier);
	}

	@Transactional
	public SupplierView updateSupplier(AuthenticatedUser user, UUID supplierId, SupplierRequest request, String ip, String ua) {
		UUID org = organizationOf(user);
		Supplier supplier = supplierRepository.findById(supplierId)
				.filter(item -> item.getOrganizationId().equals(org))
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		if (request.name() != null) {
			if (request.name().isBlank()) throw new ValidationException("name", "requis");
			supplier.setName(request.name().trim());
		}
		apply(org, supplier, request);
		supplierRepository.save(supplier);
		audit(user, "SUPPLIER_UPDATED", "Supplier", supplier.getId(), ip, ua);
		return toView(supplier);
	}

	private void apply(UUID org, Supplier supplier, SupplierRequest request) {
		if (request.taxId() != null) supplier.setTaxId(blankToNull(request.taxId()));
		if (request.phone() != null) supplier.setPhone(blankToNull(request.phone()));
		if (request.address() != null) supplier.setAddress(blankToNull(request.address()));
		if (request.active() != null) supplier.setActive(request.active());
		if (request.accountId() != null) {
			FinAccount account = accountRepository.findById(request.accountId())
					.filter(item -> item.getOrganizationId().equals(org))
					.orElseThrow(() -> new ValidationException("accountId", "compte introuvable"));
			if (!account.getNumber().startsWith("401")) throw new ValidationException("accountId", "sous-compte fournisseur (401x) attendu");
			supplier.setAccount(account);
		}
	}

	// Execution budgetaire --------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<BudgetAvailability.LineExecution> budgetExecution(AuthenticatedUser user, UUID projectId) {
		scopeGuard.requireProject(user.userId(), projectId);
		return availability.project(projectId);
	}

	// Outils ----------------------------------------------------------------------------------

	private UUID organizationOf(AuthenticatedUser user) {
		return userRepository.findById(user.userId())
				.filter(item -> item.getOrganization() != null)
				.map(item -> item.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));
	}

	private static SettingsView toView(FinanceSettings s) {
		return new SettingsView(s.getPettyExpenseCeiling(), s.getQuotesRequiredAbove(), s.getQuotesRequiredCount(),
				s.getInvoiceGapTolerancePercent(), s.getPettyJustificationDays(), s.getAdvanceJustificationDays(),
				s.isCpEndorsementRequired(), s.getVersion());
	}

	private static SupplierView toView(Supplier s) {
		return new SupplierView(s.getId(), s.getName(), s.getTaxId(), s.getPhone(), s.getAddress(),
				s.getAccount() == null ? null : s.getAccount().getId(), s.getAccount() == null ? null : s.getAccount().getNumber(),
				s.isActive());
	}

	private static BigDecimal positive(BigDecimal value, String field) {
		if (value.signum() <= 0) throw new ValidationException(field, "strictement positif");
		return value;
	}

	private static int range(int value, int min, int max, String field) {
		if (value < min || value > max) throw new ValidationException(field, "entre " + min + " et " + max);
		return value;
	}

	private static String blankToNull(String value) {
		return value.isBlank() ? null : value.trim();
	}

	private void audit(AuthenticatedUser user, String action, String type, UUID id, String ip, String ua) {
		auditService.record(AuditService.ACTOR_USER, user.userId(), action, AuditService.OUTCOME_SUCCESS, null, type,
				id.toString(), ip, ua);
	}
}
