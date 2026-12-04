// Service applicatif M6 : tableaux de bord et exports MVP.
package com.ong.se.dashboard.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.dashboard.api.dto.CreateExportRequest;
import com.ong.se.dashboard.api.dto.DashboardFilter;
import com.ong.se.dashboard.api.dto.DashboardSectionView;
import com.ong.se.dashboard.api.dto.ExportJobView;
import com.ong.se.dashboard.api.dto.MetricView;
import com.ong.se.dashboard.domain.DashboardExportJob;
import com.ong.se.dashboard.domain.ExportJobStatus;
import com.ong.se.dashboard.infrastructure.DashboardExportJobRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.indicator.domain.Indicator;
import com.ong.se.indicator.domain.IndicatorRealisation;
import com.ong.se.indicator.domain.IndicatorTarget;
import com.ong.se.indicator.infrastructure.IndicatorRealisationRepository;
import com.ong.se.indicator.infrastructure.IndicatorRepository;
import com.ong.se.indicator.infrastructure.IndicatorTargetRepository;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;

import tools.jackson.databind.ObjectMapper;

@Service
public class DashboardService {
    private static final String NOT_AVAILABLE = "NOT_AVAILABLE";
    private static final String AVAILABLE = "AVAILABLE";
    private final DashboardExportJobRepository exportJobRepository;
    private final ProjectRefRepository projectRepository;
    private final ProjectActivityRepository activityRepository;
    private final ProjectZoneRepository projectZoneRepository;
    private final IndicatorRepository indicatorRepository;
    private final IndicatorTargetRepository targetRepository;
    private final IndicatorRealisationRepository realisationRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public DashboardService(DashboardExportJobRepository exportJobRepository, ProjectRefRepository projectRepository, ProjectActivityRepository activityRepository, ProjectZoneRepository projectZoneRepository, IndicatorRepository indicatorRepository, IndicatorTargetRepository targetRepository, IndicatorRealisationRepository realisationRepository, UserRoleAssignmentRepository assignmentRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, ObjectMapper objectMapper) {
        this.exportJobRepository = exportJobRepository;
        this.projectRepository = projectRepository;
        this.activityRepository = activityRepository;
        this.projectZoneRepository = projectZoneRepository;
        this.indicatorRepository = indicatorRepository;
        this.targetRepository = targetRepository;
        this.realisationRepository = realisationRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public DashboardSectionView portfolio(AuthenticatedUser actor, DashboardFilter filter) {
        List<ProjectRef> projects = accessibleProjects(actor, filter);
        long active = projects.stream().filter(p -> !"ANNULE".equals(p.getStatus()) && !"CLOTURE".equals(p.getStatus())).count();
        List<MetricView> metrics = new ArrayList<>();
        metrics.add(metric("PROJECT_COUNT", period(filter), "count", bd(projects.size()), null, null, "projects", "VALIDATED", AVAILABLE));
        metrics.add(metric("ACTIVE_PROJECT_COUNT", period(filter), "count", bd(active), null, null, "projects", "VALIDATED", AVAILABLE));
        metrics.addAll(activityMetrics(projects, filter));
        metrics.addAll(indicatorAggregateMetrics(projects, filter));
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("projectIds", projects.stream().map(ProjectRef::getId).toList());
        return new DashboardSectionView("portfolio", AVAILABLE, metrics, details);
    }

    @Transactional(readOnly = true)
    public DashboardSectionView projectDashboard(AuthenticatedUser actor, UUID projectId, DashboardFilter filter) {
        scopeGuard.requireProject(actor.userId(), projectId);
        ProjectRef project = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        List<ProjectRef> projects = List.of(project);
        List<MetricView> metrics = new ArrayList<>();
        metrics.addAll(activityMetrics(projects, filter));
        metrics.addAll(indicatorAggregateMetrics(projects, filter));
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("projectId", projectId);
        details.put("projectName", project.getName());
        return new DashboardSectionView("project", AVAILABLE, metrics, details);
    }

    @Transactional(readOnly = true)
    public DashboardSectionView indicators(AuthenticatedUser actor, DashboardFilter filter) {
        List<ProjectRef> projects = accessibleProjects(actor, filter);
        List<MetricView> metrics = new ArrayList<>();
        for (ProjectRef project : projects) {
            for (Indicator indicator : indicatorRepository.findByProjectId(project.getId())) {
                BigDecimal target = sumTargets(indicator.getId(), filter);
                BigDecimal realised = sumRealisations(indicator.getId(), filter);
                BigDecimal value = rate(realised, target);
                metrics.add(new MetricView("INDICATOR_ACHIEVEMENT", period(filter), indicator.getUnit(), value, realised, target, "Realisations validees", Instant.now(), "VALIDATED", AVAILABLE));
            }
        }
        return new DashboardSectionView("indicators", AVAILABLE, metrics, Map.of("projectCount", projects.size()));
    }

    @Transactional(readOnly = true)
    public DashboardSectionView activities(AuthenticatedUser actor, DashboardFilter filter) {
        List<ProjectRef> projects = accessibleProjects(actor, filter);
        return new DashboardSectionView("activities", AVAILABLE, activityMetrics(projects, filter), Map.of("projectCount", projects.size()));
    }

    @Transactional(readOnly = true)
    public DashboardSectionView beneficiaries(AuthenticatedUser actor, DashboardFilter filter) {
        accessibleProjects(actor, filter);
        return new DashboardSectionView("beneficiaries", NOT_AVAILABLE, List.of(), Map.of("reason", "Module M8 non livre"));
    }

    @Transactional(readOnly = true)
    public DashboardSectionView risks(AuthenticatedUser actor, DashboardFilter filter) {
        accessibleProjects(actor, filter);
        return new DashboardSectionView("risks", NOT_AVAILABLE, List.of(), Map.of("reason", "Module M9 non livre"));
    }

    @Transactional(readOnly = true)
    public DashboardSectionView geography(AuthenticatedUser actor, DashboardFilter filter) {
        List<ProjectRef> projects = accessibleProjects(actor, filter);
        Map<String, Object> details = new LinkedHashMap<>();
        List<Map<String, Object>> coverage = new ArrayList<>();
        for (ProjectRef project : projects) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("projectId", project.getId());
            row.put("zoneCount", projectZoneRepository.findByProjectId(project.getId()).size());
            coverage.add(row);
        }
        details.put("coverage", coverage);
        List<MetricView> metrics = List.of(metric("GEOGRAPHIC_COVERAGE", period(filter), "zone", bd(coverage.stream().mapToInt(r -> ((Number) r.get("zoneCount")).intValue()).sum()), null, null, "project_zones", "VALIDATED", AVAILABLE));
        return new DashboardSectionView("geography", AVAILABLE, metrics, details);
    }

    @Transactional(readOnly = true)
    public DashboardSectionView budget(AuthenticatedUser actor, DashboardFilter filter) {
        accessibleProjects(actor, filter);
        return new DashboardSectionView("budget", NOT_AVAILABLE, List.of(), Map.of("reason", "Module M7 non livre"));
    }

    @Transactional(readOnly = true)
    public DashboardSectionView trends(AuthenticatedUser actor, DashboardFilter filter) {
        List<ProjectRef> projects = accessibleProjects(actor, filter);
        List<MetricView> metrics = new ArrayList<>();
        metrics.addAll(activityMetrics(projects, filter));
        metrics.addAll(indicatorAggregateMetrics(projects, filter));
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("groupBy", filter == null ? null : filter.groupBy());
        return new DashboardSectionView("trends", AVAILABLE, metrics, details);
    }

    @Transactional
    public ExportJobView createExport(AuthenticatedUser actor, CreateExportRequest request, String ip, String ua) {
        String format = request.format() == null ? "CSV" : request.format().trim().toUpperCase();
        if (!Set.of("CSV", "JSON").contains(format)) throw new ValidationException("format", "CSV ou JSON requis en MVP");
        DashboardExportJob job = new DashboardExportJob(userRepository.findById(actor.userId()).orElse(null), null, format);
        job.setFiltersJson(toJson(request.filters()));
        try {
            byte[] content;
            String contentType;
            String fileName;
            DashboardSectionView portfolio = portfolio(actor, request.filters());
            if ("JSON".equals(format)) {
                content = objectMapper.writeValueAsBytes(portfolio);
                contentType = "application/json";
                fileName = "dashboard-export-" + job.getId() + ".json";
            } else {
                content = toCsv(portfolio).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                contentType = "text/csv";
                fileName = "dashboard-export-" + job.getId() + ".csv";
            }
            job.setFileContent(content);
            job.setContentType(contentType);
            job.setFileName(fileName);
            job.setStatus(ExportJobStatus.READY);
            job.setCompletedAt(Instant.now());
        } catch (Exception e) {
            job.setStatus(ExportJobStatus.FAILED);
            job.setErrorMessage("Export impossible");
            job.setCompletedAt(Instant.now());
        }
        exportJobRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "DASHBOARD_EXPORT_CREATED", AuditService.OUTCOME_SUCCESS, null, "DASHBOARD_EXPORT_JOB", job.getId().toString(), null, null, ip, ua);
        return toExportView(job);
    }

    @Transactional(readOnly = true)
    public ExportJobView getExport(AuthenticatedUser actor, UUID jobId) {
        DashboardExportJob job = exportJobRepository.findById(jobId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (job.getRequestedBy() == null || !job.getRequestedBy().getId().equals(actor.userId())) throw new NotFoundException("Ressource introuvable.");
        return toExportView(job);
    }

    @Transactional(readOnly = true)
    public DashboardExportJob getExportFile(AuthenticatedUser actor, UUID jobId) {
        DashboardExportJob job = exportJobRepository.findById(jobId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (job.getRequestedBy() == null || !job.getRequestedBy().getId().equals(actor.userId())) throw new NotFoundException("Ressource introuvable.");
        if (job.getStatus() != ExportJobStatus.READY || job.getFileContent() == null) throw new NotFoundException("Export non disponible.");
        return job;
    }

    private List<ProjectRef> accessibleProjects(AuthenticatedUser actor, DashboardFilter filter) {
        List<ProjectRef> projects;
        List<UUID> requested = filter == null ? null : filter.projectIds();
        if (requested != null && !requested.isEmpty()) {
            projects = new ArrayList<>();
            for (UUID pid : requested) {
                scopeGuard.requireProject(actor.userId(), pid);
                projectRepository.findById(pid).ifPresent(projects::add);
            }
        } else {
            projects = projectsAccessibleTo(actor.userId());
        }
        return projects;
    }

    private List<ProjectRef> projectsAccessibleTo(UUID userId) {
        if (userId == null) return List.of();
        var assignments = assignmentRepository.findByUserId(userId);
        java.util.Set<UUID> projectIds = new java.util.LinkedHashSet<>();
        java.util.Set<UUID> orgIds = new java.util.LinkedHashSet<>();
        for (var a : assignments) {
            if (a.getProject() != null) projectIds.add(a.getProject().getId());
            else if (a.getOrganization() != null) orgIds.add(a.getOrganization().getId());
        }
        for (UUID orgId : orgIds) for (ProjectRef p : projectRepository.findByOrganizationId(orgId)) projectIds.add(p.getId());
        List<ProjectRef> out = new ArrayList<>();
        for (UUID pid : projectIds) projectRepository.findById(pid).ifPresent(out::add);
        return out;
    }

    private List<MetricView> activityMetrics(List<ProjectRef> projects, DashboardFilter filter) {
        long planned = 0, inProgress = 0, delayed = 0, completed = 0;
        for (ProjectRef p : projects) {
            for (ProjectActivity a : activityRepository.findByProjectId(p.getId())) {
                if (!inPeriod(a, filter)) continue;
                String s = a.getStatus() == null ? "" : a.getStatus();
                if ("ACHEVEE".equals(s)) completed++;
                else if ("EN_RETARD".equals(s)) delayed++;
                else if ("EN_COURS".equals(s)) inProgress++;
                else planned++;
            }
        }
        List<MetricView> m = new ArrayList<>();
        m.add(metric("ACTIVITIES_PLANNED", period(filter), "count", bd(planned), null, null, "project_activities", "VALIDATED", AVAILABLE));
        m.add(metric("ACTIVITIES_IN_PROGRESS", period(filter), "count", bd(inProgress), null, null, "project_activities", "VALIDATED", AVAILABLE));
        m.add(metric("ACTIVITIES_DELAYED", period(filter), "count", bd(delayed), null, null, "project_activities", "VALIDATED", AVAILABLE));
        m.add(metric("ACTIVITIES_COMPLETED", period(filter), "count", bd(completed), null, null, "project_activities", "VALIDATED", AVAILABLE));
        return m;
    }

    private List<MetricView> indicatorAggregateMetrics(List<ProjectRef> projects, DashboardFilter filter) {
        BigDecimal num = BigDecimal.ZERO;
        BigDecimal den = BigDecimal.ZERO;
        for (ProjectRef p : projects) {
            for (Indicator i : indicatorRepository.findByProjectId(p.getId())) {
                BigDecimal t = sumTargets(i.getId(), filter);
                BigDecimal r = sumRealisations(i.getId(), filter);
                if (t != null && t.compareTo(BigDecimal.ZERO) > 0) { den = den.add(t); num = num.add(r == null ? BigDecimal.ZERO : r); }
            }
        }
        BigDecimal value = rate(num, den);
        return List.of(new MetricView("INDICATOR_ACHIEVEMENT_AGGREGATE", period(filter), "%", value, num, den, "Realisations validees / Cibles", Instant.now(), "VALIDATED", AVAILABLE));
    }

    private boolean inPeriod(ProjectActivity a, DashboardFilter filter) {
        if (filter == null) return true;
        LocalDate from = filter.from();
        LocalDate to = filter.to();
        if (from == null && to == null) return true;
        LocalDate start = a.getStartDate();
        LocalDate end = a.getEndDate();
        if (start == null && end == null) return true;
        if (to != null && start != null && start.isAfter(to)) return false;
        if (from != null && end != null && end.isBefore(from)) return false;
        return true;
    }

    private BigDecimal sumTargets(UUID indicatorId, DashboardFilter filter) {
        BigDecimal sum = BigDecimal.ZERO;
        for (IndicatorTarget t : targetRepository.findByIndicatorId(indicatorId)) {
            if (filter != null) {
                if (filter.from() != null && t.getPeriodEnd().isBefore(filter.from())) continue;
                if (filter.to() != null && t.getPeriodStart().isAfter(filter.to())) continue;
            }
            if (t.getTargetValue() != null) sum = sum.add(t.getTargetValue());
        }
        return sum;
    }

    private BigDecimal sumRealisations(UUID indicatorId, DashboardFilter filter) {
        BigDecimal sum = BigDecimal.ZERO;
        for (IndicatorRealisation r : realisationRepository.findByIndicatorId(indicatorId)) {
            if (r.getStatus() == null || (!"SUM_VALIDATED".equals(r.getStatus().name()) && !"VALIDATED".equals(r.getStatus().name()))) continue;
            if (filter != null) {
                if (filter.from() != null && r.getPeriodEnd().isBefore(filter.from())) continue;
                if (filter.to() != null && r.getPeriodStart().isAfter(filter.to())) continue;
            }
            if (r.getValue() != null) sum = sum.add(r.getValue());
        }
        return sum;
    }

    private static BigDecimal rate(BigDecimal num, BigDecimal den) {
        if (den == null || den.compareTo(BigDecimal.ZERO) == 0) return null;
        if (num == null) num = BigDecimal.ZERO;
        return num.multiply(BigDecimal.valueOf(100)).divide(den, 2, RoundingMode.HALF_UP);
    }

    private static String period(DashboardFilter filter) {
        if (filter == null || (filter.from() == null && filter.to() == null)) return "ALL";
        return String.valueOf(filter.from()) + "/" + String.valueOf(filter.to());
    }

    private static BigDecimal bd(long v) { return BigDecimal.valueOf(v); }
    private static MetricView metric(String metric, String period, String unit, BigDecimal value, BigDecimal numerator, BigDecimal denominator, String source, String validationStatus, String sourceStatus) {
        return new MetricView(metric, period, unit, value, numerator, denominator, source, Instant.now(), validationStatus, sourceStatus);
    }

    private ExportJobView toExportView(DashboardExportJob job) {
        String url = job.getStatus() == ExportJobStatus.READY ? "/api/v1/dashboards/exports/" + job.getId() + "/download" : null;
        return new ExportJobView(job.getId(), job.getStatus().name(), job.getFormat(), job.getFileName(), url, job.getErrorMessage(), job.getCreatedAt(), job.getCompletedAt());
    }

    private String toJson(Object o) { try { return o == null ? null : objectMapper.writeValueAsString(o); } catch (Exception e) { return null; } }

    private String toCsv(DashboardSectionView section) {
        StringBuilder sb = new StringBuilder();
        sb.append("metric,period,unit,value,numerator,denominator,source,updatedAt,validationStatus,sourceStatus\n");
        for (MetricView m : section.metrics()) {
            sb.append(esc(m.metric())).append(',').append(esc(m.period())).append(',').append(esc(m.unit())).append(',')
              .append(m.value()).append(',').append(m.numerator()).append(',').append(m.denominator()).append(',')
              .append(esc(m.source())).append(',').append(m.updatedAt()).append(',').append(esc(m.validationStatus())).append(',').append(esc(m.sourceStatus())).append('\n');
        }
        return sb.toString();
    }

    private static String esc(String s) { if (s == null) return ""; String v = s.replace("\"", "\"\""); return v.contains(",") || v.contains("\"") ? "\"" + v + "\"" : v; }
}
