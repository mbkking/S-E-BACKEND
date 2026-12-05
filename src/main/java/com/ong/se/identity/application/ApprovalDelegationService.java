// Service applicatif des delegations d approbation (A2.6 MVP).
package com.ong.se.identity.application;
import java.time.Instant; import java.util.List; import java.util.UUID;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode; import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.api.dto.ApprovalDelegationRequest; import com.ong.se.identity.api.dto.ApprovalDelegationView;
import com.ong.se.identity.domain.ApprovalDelegation; import com.ong.se.identity.infrastructure.persistence.ApprovalDelegationRepository; import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
@Service
public class ApprovalDelegationService {
    private final ApprovalDelegationRepository repository; private final UserRepository userRepository; private final ProjectRefRepository projectRepository; private final ScopeGuard scopeGuard; private final AuditService auditService; private final boolean delegationsEnabled;
    public ApprovalDelegationService(ApprovalDelegationRepository repository, UserRepository userRepository, ProjectRefRepository projectRepository, ScopeGuard scopeGuard, AuditService auditService, @Value("${app.features.delegations-enabled:false}") boolean delegationsEnabled) {
        this.repository = repository; this.userRepository = userRepository; this.projectRepository = projectRepository; this.scopeGuard = scopeGuard; this.auditService = auditService; this.delegationsEnabled = delegationsEnabled;
    }
    @Transactional(readOnly = true)
    public List<ApprovalDelegationView> listMine(AuthenticatedUser actor) {
        requireEnabled();
        return repository.findByDelegatorIdOrderByCreatedAtDesc(actor.userId()).stream().map(this::toView).toList();
    }
    @Transactional
    public ApprovalDelegationView create(AuthenticatedUser actor, ApprovalDelegationRequest req, String ip, String ua) {
        requireEnabled();
        if (req.delegateUserId() == null || req.startsAt() == null || req.endsAt() == null) throw new ApiException(ErrorCode.BAD_REQUEST, "Champs delegation invalides");
        if (actor.userId().equals(req.delegateUserId())) throw new ApiException(ErrorCode.BAD_REQUEST, "Auto-delegation interdite");
        if (req.endsAt().isBefore(req.startsAt())) throw new ApiException(ErrorCode.BAD_REQUEST, "Periode delegation invalide");
        var delegator = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        var delegate = userRepository.findById(req.delegateUserId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        com.ong.se.project.domain.ProjectRef project = null;
        if (req.projectId() != null) {
            scopeGuard.requireProject(actor.userId(), req.projectId());
            project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        }
        String module = (req.moduleCode() == null || req.moduleCode().isBlank()) ? "REPORT" : req.moduleCode().trim().toUpperCase();
        ApprovalDelegation d = repository.save(new ApprovalDelegation(delegator, delegate, project, module, req.startsAt(), req.endsAt(), req.reason()));
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "APPROVAL_DELEGATION_CREATED", AuditService.OUTCOME_SUCCESS, null, "ApprovalDelegation", d.getId().toString(), ip, ua);
        return toView(d);
    }
    @Transactional
    public void revoke(AuthenticatedUser actor, UUID delegationId, String ip, String ua) {
        requireEnabled();
        ApprovalDelegation d = repository.findById(delegationId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!d.getDelegator().getId().equals(actor.userId())) throw new NotFoundException("Ressource introuvable.");
        if (d.getRevokedAt() == null) {
            d.setRevokedAt(Instant.now()); repository.save(d);
            auditService.record(AuditService.ACTOR_USER, actor.userId(), "APPROVAL_DELEGATION_REVOKED", AuditService.OUTCOME_SUCCESS, null, "ApprovalDelegation", d.getId().toString(), ip, ua);
        }
    }
    /**
     * Les delegations d'approbation sont hors perimetre du Module 0 (arbitrage 8,
     * reportees en P1). L'interrupteur reste desactive par defaut et aucun droit
     * de delegation n'est expose tant que le partage inter-utilisateurs n'est pas
     * cadre.
     */
    private void requireEnabled() {
        if (!delegationsEnabled) {
            throw new ApiException(ErrorCode.NOT_IMPLEMENTED,
                    "Les delegations d'approbation sont reportees en phase P1 et desactivees.");
        }
    }
    private ApprovalDelegationView toView(ApprovalDelegation d) {
        return new ApprovalDelegationView(d.getId(), d.getDelegator().getId(), d.getDelegate().getId(), d.getProject() == null ? null : d.getProject().getId(), d.getModuleCode(), d.getStartsAt(), d.getEndsAt(), d.getReason(), d.getRevokedAt(), d.getCreatedAt());
    }
}
