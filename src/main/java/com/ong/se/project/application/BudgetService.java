// Service applicatif budget light (A2.10 MVP).
package com.ong.se.project.application;
import java.math.BigDecimal; import java.util.List; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode; import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.project.api.dto.BudgetLineRequest; import com.ong.se.project.api.dto.BudgetLineView;
import com.ong.se.project.domain.BudgetLine;
import com.ong.se.project.infrastructure.BudgetLineRepository; import com.ong.se.project.infrastructure.ProjectRefRepository;
@Service
public class BudgetService {
    private final BudgetLineRepository repository; private final ProjectRefRepository projectRepository; private final ScopeGuard scopeGuard; private final AuditService auditService;
    public BudgetService(BudgetLineRepository repository, ProjectRefRepository projectRepository, ScopeGuard scopeGuard, AuditService auditService) { this.repository = repository; this.projectRepository = projectRepository; this.scopeGuard = scopeGuard; this.auditService = auditService; }
    @Transactional(readOnly = true)
    public List<BudgetLineView> list(AuthenticatedUser actor, UUID projectId) {
        scopeGuard.requireProject(actor.userId(), projectId);
        return repository.findByProjectIdOrderByCodeAsc(projectId).stream().map(this::toView).toList();
    }
    @Transactional
    public BudgetLineView create(AuthenticatedUser actor, UUID projectId, BudgetLineRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), projectId);
        var project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (req.code() == null || req.code().isBlank() || req.label() == null || req.label().isBlank()) throw new ApiException(ErrorCode.BAD_REQUEST, "Champs budget invalides");
        if (repository.existsByProjectIdAndCodeIgnoreCase(projectId, req.code().trim())) throw new ApiException(ErrorCode.CONFLICT, "Code budget deja existant");
        BudgetLine line = new BudgetLine(project, req.code().trim(), req.label().trim());
        apply(line, req);
        line = repository.save(line);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "BUDGET_LINE_CREATED", AuditService.OUTCOME_SUCCESS, null, "BudgetLine", line.getId().toString(), ip, ua);
        return toView(line);
    }
    @Transactional
    public BudgetLineView update(AuthenticatedUser actor, UUID projectId, UUID lineId, BudgetLineRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), projectId);
        BudgetLine line = repository.findById(lineId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!line.getProject().getId().equals(projectId)) throw new NotFoundException("Ressource introuvable.");
        if (req.code() != null && !req.code().isBlank()) line.setCode(req.code().trim());
        if (req.label() != null && !req.label().isBlank()) line.setLabel(req.label().trim());
        apply(line, req);
        line = repository.save(line);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "BUDGET_LINE_UPDATED", AuditService.OUTCOME_SUCCESS, null, "BudgetLine", line.getId().toString(), ip, ua);
        return toView(line);
    }
    private void apply(BudgetLine line, BudgetLineRequest req) {
        if (req.plannedAmount() != null) line.setPlannedAmount(req.plannedAmount());
        if (req.committedAmount() != null) line.setCommittedAmount(req.committedAmount());
        if (req.actualAmount() != null) line.setActualAmount(req.actualAmount());
        if (req.currency() != null && !req.currency().isBlank()) line.setCurrency(req.currency().trim().toUpperCase());
        if (req.periodLabel() != null) line.setPeriodLabel(req.periodLabel());
        if (line.getPlannedAmount() == null) line.setPlannedAmount(BigDecimal.ZERO);
        if (line.getCommittedAmount() == null) line.setCommittedAmount(BigDecimal.ZERO);
        if (line.getActualAmount() == null) line.setActualAmount(BigDecimal.ZERO);
    }
    private BudgetLineView toView(BudgetLine l) {
        return new BudgetLineView(l.getId(), l.getProject().getId(), l.getCode(), l.getLabel(), l.getPlannedAmount(), l.getCommittedAmount(), l.getActualAmount(), l.getCurrency(), l.getPeriodLabel(), l.getCreatedAt(), l.getUpdatedAt());
    }
}
