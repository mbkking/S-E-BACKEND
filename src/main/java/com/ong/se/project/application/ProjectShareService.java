// Service applicatif des partages projet (A1.2 MVP).
package com.ong.se.project.application;
import java.time.Instant; import java.util.List; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode; import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.api.dto.ProjectShareRequest; import com.ong.se.project.api.dto.ProjectShareView;
import com.ong.se.project.domain.ProjectShare;
import com.ong.se.project.infrastructure.ProjectRefRepository; import com.ong.se.project.infrastructure.ProjectShareRepository;

@Service
public class ProjectShareService {
    private final ProjectShareRepository shareRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    public ProjectShareService(ProjectShareRepository shareRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService) {
        this.shareRepository = shareRepository; this.projectRepository = projectRepository; this.userRepository = userRepository; this.scopeGuard = scopeGuard; this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProjectShareView> list(AuthenticatedUser actor, UUID projectId) {
        scopeGuard.requireProject(actor.userId(), projectId);
        return shareRepository.findByProjectIdAndRevokedAtIsNullOrderByCreatedAtDesc(projectId).stream().map(this::toView).toList();
    }

    @Transactional
    public ProjectShareView create(AuthenticatedUser actor, UUID projectId, ProjectShareRequest request, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), projectId);
        var project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        var user = userRepository.findById(request.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (shareRepository.existsByProjectIdAndUserIdAndRevokedAtIsNull(projectId, user.getId())) {
            throw new ApiException(ErrorCode.CONFLICT, "Partage deja existant");
        }
        var grantedBy = userRepository.findById(actor.userId()).orElse(null);
        ProjectShare share = shareRepository.save(new ProjectShare(project, user, grantedBy, request.expiresAt()));
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "PROJECT_SHARE_CREATED", AuditService.OUTCOME_SUCCESS, null, "ProjectShare", share.getId().toString(), ip, ua);
        return toView(share);
    }

    @Transactional
    public void revoke(AuthenticatedUser actor, UUID projectId, UUID shareId, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), projectId);
        ProjectShare share = shareRepository.findById(shareId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!share.getProject().getId().equals(projectId)) throw new NotFoundException("Ressource introuvable.");
        if (share.getRevokedAt() == null) {
            share.setRevokedAt(Instant.now());
            shareRepository.save(share);
            auditService.record(AuditService.ACTOR_USER, actor.userId(), "PROJECT_SHARE_REVOKED", AuditService.OUTCOME_SUCCESS, null, "ProjectShare", share.getId().toString(), ip, ua);
        }
    }

    private ProjectShareView toView(ProjectShare s) {
        return new ProjectShareView(s.getId(), s.getProject().getId(), s.getUser().getId(), s.getUser().getEmail(), s.isReadOnly(), s.getExpiresAt(), s.getRevokedAt(), s.getCreatedAt());
    }
}
