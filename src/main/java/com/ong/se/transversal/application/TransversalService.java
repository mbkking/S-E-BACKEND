// Service applicatif M11 : services transversaux MVP.
package com.ong.se.transversal.application;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.document.application.ObjectStorageService;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;
import com.ong.se.transversal.api.dto.ExportStatusView;
import com.ong.se.transversal.api.dto.GenerateReportRequest;
import com.ong.se.transversal.api.dto.ImportJobErrorsView;
import com.ong.se.transversal.api.dto.ImportJobView;
import com.ong.se.transversal.api.dto.NotificationPreferencesView;
import com.ong.se.transversal.api.dto.ReportJobView;
import com.ong.se.transversal.api.dto.RiskMatrixView;
import com.ong.se.transversal.api.dto.SettingView;
import com.ong.se.transversal.domain.ImportJob;
import com.ong.se.transversal.domain.JobStatus;
import com.ong.se.transversal.domain.NotificationPreference;
import com.ong.se.transversal.domain.OrganizationSetting;
import com.ong.se.transversal.domain.ReportJob;
import com.ong.se.transversal.infrastructure.ImportJobRepository;
import com.ong.se.transversal.infrastructure.NotificationPreferenceRepository;
import com.ong.se.transversal.infrastructure.OrganizationSettingRepository;
import com.ong.se.transversal.infrastructure.ReportJobRepository;

@Service
public class TransversalService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final OrganizationSettingRepository settingRepository;
    private final NotificationPreferenceRepository notificationRepository;
    private final ReportJobRepository reportRepository;
    private final ImportJobRepository importRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final ObjectStorageService storageService;
    private final ObjectMapper objectMapper;
    private final RegionRepository regionRepository;
    private final DepartmentRepository departmentRepository;
    private final CommuneRepository communeRepository;
    private final VillageRepository villageRepository;

    public TransversalService(OrganizationSettingRepository settingRepository, NotificationPreferenceRepository notificationRepository, ReportJobRepository reportRepository, ImportJobRepository importRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, ObjectStorageService storageService, ObjectMapper objectMapper,
            RegionRepository regionRepository, DepartmentRepository departmentRepository, CommuneRepository communeRepository, VillageRepository villageRepository) {
        this.settingRepository = settingRepository; this.notificationRepository = notificationRepository; this.reportRepository = reportRepository; this.importRepository = importRepository; this.projectRepository = projectRepository; this.userRepository = userRepository; this.scopeGuard = scopeGuard; this.auditService = auditService; this.storageService = storageService; this.objectMapper = objectMapper;
        this.regionRepository = regionRepository; this.departmentRepository = departmentRepository; this.communeRepository = communeRepository; this.villageRepository = villageRepository;
    }

    @Transactional(readOnly = true)
    public List<SettingView> getSettings() {
        return settingRepository.findAllByOrderBySettingKeyAsc().stream().map(this::toSettingView).toList();
    }

    @Transactional
    public List<SettingView> patchSettings(AuthenticatedUser actor, Map<String, Object> settings, String ip, String ua) {
        if (settings == null || settings.isEmpty()) return getSettings();
        for (Map.Entry<String, Object> e : settings.entrySet()) {
            if (e.getKey() == null || e.getKey().isBlank()) continue;
            OrganizationSetting s = settingRepository.findBySettingKey(e.getKey()).orElseGet(() -> new OrganizationSetting(e.getKey(), "{}"));
            s.setSettingValue(writeJson(e.getValue()));
            s.setUpdatedBy(userRepository.findById(actor.userId()).orElse(null));
            settingRepository.save(s);
        }
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "SETTINGS_UPDATED", AuditService.OUTCOME_SUCCESS, null, "OrganizationSetting", "settings", ip, ua);
        return getSettings();
    }

    @Transactional(readOnly = true)
    public RiskMatrixView getRiskMatrix() {
        OrganizationSetting s = settingRepository.findBySettingKey("risk-matrix").orElse(null);
        if (s == null) return new RiskMatrixView(5, Map.of("LOW", Map.of("max", 4), "MEDIUM", Map.of("max", 9), "HIGH", Map.of("max", 15), "CRITICAL", Map.of("max", 25)));
        Map<String, Object> value = readMap(s.getSettingValue());
        int scaleMax = value.get("scaleMax") instanceof Number n ? n.intValue() : 5;
        Object thresholds = value.get("thresholds");
        Map<String, Object> th = thresholds instanceof Map<?, ?> m ? castMap(m) : Map.of();
        return new RiskMatrixView(scaleMax, th);
    }

    @Transactional
    public RiskMatrixView putRiskMatrix(AuthenticatedUser actor, RiskMatrixView request, String ip, String ua) {
        if (request == null) throw new ApiException(ErrorCode.BAD_REQUEST, "Requete invalide");
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("scaleMax", request.scaleMax() <= 0 ? 5 : request.scaleMax());
        value.put("thresholds", request.thresholds() == null ? Map.of() : request.thresholds());
        OrganizationSetting s = settingRepository.findBySettingKey("risk-matrix").orElseGet(() -> new OrganizationSetting("risk-matrix", "{}"));
        s.setSettingValue(writeJson(value));
        s.setUpdatedBy(userRepository.findById(actor.userId()).orElse(null));
        settingRepository.save(s);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "RISK_MATRIX_UPDATED", AuditService.OUTCOME_SUCCESS, null, "OrganizationSetting", "risk-matrix", ip, ua);
        return getRiskMatrix();
    }

    @Transactional(readOnly = true)
    public NotificationPreferencesView getNotificationPreferences(AuthenticatedUser actor) {
        NotificationPreference pref = notificationRepository.findByUserId(actor.userId()).orElse(null);
        return new NotificationPreferencesView(pref == null ? Map.of() : readMap(pref.getPreferences()));
    }

    @Transactional
    public NotificationPreferencesView putNotificationPreferences(AuthenticatedUser actor, Map<String, Object> preferences, String ip, String ua) {
        NotificationPreference pref = notificationRepository.findByUserId(actor.userId()).orElseGet(() -> new NotificationPreference(userRepository.findById(actor.userId()).orElse(null), "{}"));
        pref.setPreferences(writeJson(preferences == null ? Map.of() : preferences));
        notificationRepository.save(pref);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "NOTIFICATION_PREFERENCES_UPDATED", AuditService.OUTCOME_SUCCESS, null, "NotificationPreference", actor.userId().toString(), ip, ua);
        return getNotificationPreferences(actor);
    }

    @Transactional
    public ReportJobView generateReport(AuthenticatedUser actor, GenerateReportRequest req, String ip, String ua) {
        if (req.projectId() != null) scopeGuard.requireProject(actor.userId(), req.projectId());
        ReportJob job = new ReportJob(req.type().trim(), req.format().trim().toUpperCase());
        if (req.projectId() != null) job.setProject(projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        job.setFilters(writeJson(req.filters() == null ? Map.of() : req.filters()));
        job.setPeriodStart(req.periodStart()); job.setPeriodEnd(req.periodEnd());
        job.setRequestedBy(userRepository.findById(actor.userId()).orElse(null));
        job.setStatus(JobStatus.RUNNING);
        reportRepository.save(job);
        try {
            String content = buildReportContent(job);
            String ext = "CSV".equalsIgnoreCase(job.getFormat()) ? "csv" : "json";
            String ct = "CSV".equalsIgnoreCase(job.getFormat()) ? "text/csv" : "application/json";
            String key = "reports/report-" + job.getId() + "." + ext;
            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            storageService.store(key, new ByteArrayInputStream(bytes), bytes.length);
            job.setStorageKey(key); job.setFileName("report-" + job.getId() + "." + ext); job.setContentType(ct);
            job.setStatus(JobStatus.SUCCESS); job.setCompletedAt(Instant.now()); job.setExtractionDate(Instant.now()); job.setCalculationVersion("MVP-1");
        } catch (Exception e) {
            job.setStatus(JobStatus.FAILED); job.setErrorMessage("Echec generation rapport"); job.setCompletedAt(Instant.now());
        }
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_GENERATED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    @Transactional(readOnly = true)
    public Page<ReportJobView> listReports(AuthenticatedUser actor, Pageable pageable) {
        return reportRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toReportView);
    }

    @Transactional(readOnly = true)
    public ReportJobView getReport(AuthenticatedUser actor, UUID reportId) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (job.getProject() != null) scopeGuard.requireProject(actor.userId(), job.getProject().getId());
        return toReportView(job);
    }

    @Transactional
    public ReportJobView submitReport(AuthenticatedUser actor, UUID reportId, String comment, String ip, String ua) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (job.getProject() != null) scopeGuard.requireProject(actor.userId(), job.getProject().getId());
        if (!"DRAFT".equals(job.getWorkflowStatus()) && !"REJECTED".equals(job.getWorkflowStatus())) throw new ApiException(ErrorCode.CONFLICT, "Rapport non soumis");
        job.setWorkflowStatus("IN_REVIEW"); job.setSubmittedAt(Instant.now()); job.setReviewComment(comment);
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_SUBMITTED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    @Transactional
    public ReportJobView approveReport(AuthenticatedUser actor, UUID reportId, String comment, String ip, String ua) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (job.getProject() != null) scopeGuard.requireProject(actor.userId(), job.getProject().getId());
        if (!"IN_REVIEW".equals(job.getWorkflowStatus())) throw new ApiException(ErrorCode.CONFLICT, "Rapport non en revue");
        job.setWorkflowStatus("APPROVED"); job.setApprovedAt(Instant.now()); job.setRejectedAt(null);
        job.setReviewedBy(userRepository.findById(actor.userId()).orElse(null)); job.setReviewComment(comment);
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_APPROVED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    @Transactional
    public ReportJobView rejectReport(AuthenticatedUser actor, UUID reportId, String comment, String ip, String ua) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (job.getProject() != null) scopeGuard.requireProject(actor.userId(), job.getProject().getId());
        if (!"IN_REVIEW".equals(job.getWorkflowStatus())) throw new ApiException(ErrorCode.CONFLICT, "Rapport non en revue");
        job.setWorkflowStatus("REJECTED"); job.setRejectedAt(Instant.now());
        job.setReviewedBy(userRepository.findById(actor.userId()).orElse(null)); job.setReviewComment(comment);
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_REJECTED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    @Transactional
    public ReportJobView publishReport(AuthenticatedUser actor, UUID reportId, String ip, String ua) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (job.getProject() != null) scopeGuard.requireProject(actor.userId(), job.getProject().getId());
        if (job.getStatus() != JobStatus.SUCCESS && job.getStatus() != JobStatus.PUBLISHED) throw new ApiException(ErrorCode.CONFLICT, "Rapport non publiable");
        if ("REJECTED".equals(job.getWorkflowStatus())) throw new ApiException(ErrorCode.CONFLICT, "Rapport rejete");
        job.setStatus(JobStatus.PUBLISHED); job.setPublishedAt(Instant.now()); job.setWorkflowStatus("PUBLISHED");
        if (job.getExtractionDate() == null) job.setExtractionDate(Instant.now());
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_PUBLISHED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    @Transactional(readOnly = true)
    public LoadedArtifact downloadReport(AuthenticatedUser actor, UUID reportId) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (job.getProject() != null) scopeGuard.requireProject(actor.userId(), job.getProject().getId());
        if (job.getStorageKey() == null) throw new NotFoundException(NOT_FOUND);
        try {
            return new LoadedArtifact(job.getFileName(), job.getContentType() == null ? "application/octet-stream" : job.getContentType(), storageService.load(job.getStorageKey()).readAllBytes());
        } catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Echec lecture rapport"); }
    }

    @Transactional
    public ImportJobView createImport(AuthenticatedUser actor, String importType, String fileName, String csvContent, String ip, String ua) {
        ImportJob job = new ImportJob(importType, fileName == null ? "import.csv" : fileName);
        job.setRequestedBy(userRepository.findById(actor.userId()).orElse(null));
        job.setStatus(JobStatus.RUNNING);
        importRepository.save(job);
        List<Map<String, Object>> errors = new ArrayList<>();
        int total = 0; int accepted = 0; int rejected = 0; int warning = 0;
        String[] lines = csvContent == null ? new String[0] : csvContent.split("\\R");
        String header = lines.length > 0 ? lines[0].toLowerCase() : "";
        String headerError = validateImportHeader(importType, header);
        if (headerError != null) {
            errors.add(Map.of("line", 1, "status", "REJECTED", "reason", headerError));
            rejected = Math.max(0, lines.length - 1);
            total = rejected;
        } else {
            Map<String, Integer> idx = headerIndex(lines[0]);
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty()) continue;
                total++;
                String[] cols = line.split(",", -1);
                try {
                    boolean ok = processImportRow(importType, idx, cols);
                    if (ok) accepted++; else { rejected++; errors.add(Map.of("line", i + 1, "status", "REJECTED", "reason", "Ligne invalide")); }
                } catch (Exception e) {
                    rejected++; errors.add(Map.of("line", i + 1, "status", "REJECTED", "reason", "Ligne invalide"));
                }
            }
        }
        job.setTotalRows(total); job.setAcceptedRows(accepted); job.setRejectedRows(rejected); job.setWarningRows(warning);
        job.setErrors(writeJson(errors));
        job.setStatus(rejected > 0 && accepted == 0 ? JobStatus.FAILED : (rejected > 0 ? JobStatus.SUCCESS : JobStatus.SUCCESS));
        job.setCompletedAt(Instant.now());
        importRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "IMPORT_CREATED", AuditService.OUTCOME_SUCCESS, null, "ImportJob", job.getId().toString(), ip, ua);
        return toImportView(job);
    }

    @Transactional(readOnly = true)
    public ImportJobView getImport(AuthenticatedUser actor, UUID jobId) {
        ImportJob job = importRepository.findById(jobId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!canReadImport(actor, job)) throw new NotFoundException(NOT_FOUND);
        return toImportView(job);
    }

    @Transactional(readOnly = true)
    public ImportJobErrorsView getImportErrors(AuthenticatedUser actor, UUID jobId) {
        ImportJob job = importRepository.findById(jobId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!canReadImport(actor, job)) throw new NotFoundException(NOT_FOUND);
        List<Object> errors = readList(job.getErrors());
        return new ImportJobErrorsView(job.getId(), errors);
    }

    @Transactional(readOnly = true)
    public ExportStatusView getExportStatus(AuthenticatedUser actor, UUID jobId) {
        ReportJob report = reportRepository.findById(jobId).orElse(null);
        if (report != null) {
            if (report.getProject() != null) scopeGuard.requireProject(actor.userId(), report.getProject().getId());
            String url = (report.getStatus() == JobStatus.SUCCESS || report.getStatus() == JobStatus.PUBLISHED) ? "/api/v1/reports/" + report.getId() + "/download" : null;
            return new ExportStatusView(report.getId(), report.getStatus().name(), url, report.getCompletedAt(), report.getErrorMessage());
        }
        ImportJob imp = importRepository.findById(jobId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!canReadImport(actor, imp)) throw new NotFoundException(NOT_FOUND);
        return new ExportStatusView(imp.getId(), imp.getStatus().name(), null, imp.getCompletedAt(), null);
    }

    public record LoadedArtifact(String fileName, String contentType, byte[] bytes) {}

    private SettingView toSettingView(OrganizationSetting s) { return new SettingView(s.getSettingKey(), readJsonValue(s.getSettingValue()), s.getUpdatedAt()); }
    private ReportJobView toReportView(ReportJob j) {
        String url = (j.getStatus() == JobStatus.SUCCESS || j.getStatus() == JobStatus.PUBLISHED) && j.getStorageKey() != null ? "/api/v1/reports/" + j.getId() + "/download" : null;
        return new ReportJobView(j.getId(), j.getReportType(), j.getProject() == null ? null : j.getProject().getId(), j.getFormat(), j.getStatus().name(), j.getWorkflowStatus(), j.getFileName(), url, j.getPublishedAt(), j.getExtractionDate(), j.getCreatedAt(), j.getCompletedAt(), j.getErrorMessage(), j.getReviewComment());
    }
    private ImportJobView toImportView(ImportJob j) { return new ImportJobView(j.getId(), j.getImportType(), j.getStatus().name(), j.getFileName(), j.getTotalRows(), j.getAcceptedRows(), j.getRejectedRows(), j.getWarningRows(), j.getCreatedAt(), j.getCompletedAt()); }
    private boolean canReadImport(AuthenticatedUser actor, ImportJob job) {
        if (job.getRequestedBy() != null && actor.userId().equals(job.getRequestedBy().getId())) return true;
        return actor != null; // RBAC enforced at controller; admin/authorized readers allowed
    }
    private String buildReportContent(ReportJob job) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("reportId", job.getId()); payload.put("type", job.getReportType()); payload.put("status", job.getStatus().name());
        payload.put("projectId", job.getProject() == null ? null : job.getProject().getId()); payload.put("filters", readMap(job.getFilters()));
        payload.put("periodStart", job.getPeriodStart()); payload.put("periodEnd", job.getPeriodEnd());
        payload.put("generatedAt", Instant.now().toString()); payload.put("calculationVersion", "MVP-1");
        if ("CSV".equalsIgnoreCase(job.getFormat())) {
            return "reportId,type,status,projectId,generatedAt\n" + job.getId() + "," + csv(job.getReportType()) + "," + job.getStatus().name() + "," + (job.getProject()==null?"":job.getProject().getId()) + "," + Instant.now() + "\n";
        }
        return writeJson(payload);
    }
    private static String csv(String v) { return v == null ? "" : v.replace(",", " "); }
    private static String validateImportHeader(String importType, String header) {
        if (header == null || header.isBlank()) return "En-tete CSV manquant";
        String h = header.toLowerCase();
        return switch (importType == null ? "" : importType.toUpperCase()) {
            case "PROJECTS" -> (h.contains("code") && h.contains("name")) ? null : "Colonnes requises: code,name";
            case "BENEFICIARIES" -> (h.contains("name") || h.contains("fullname") || h.contains("nom")) ? null : "Colonnes requises: name/fullName";
            case "INDICATORS" -> (h.contains("code") || h.contains("name") || h.contains("indicator")) ? null : "Colonnes requises: code/name";
            case "REGIONS" -> (h.contains("code") && h.contains("name")) ? null : "Colonnes requises: code,name";
            case "DEPARTMENTS" -> (h.contains("code") && h.contains("name") && (h.contains("regioncode") || h.contains("region_id") || h.contains("regioncode"))) ? null : "Colonnes requises: regionCode,code,name";
            case "COMMUNES" -> (h.contains("code") && h.contains("name") && (h.contains("departmentcode") || h.contains("department_id"))) ? null : "Colonnes requises: departmentCode,code,name";
            case "VILLAGES" -> (h.contains("code") && h.contains("name") && (h.contains("communecode") || h.contains("commune_id"))) ? null : "Colonnes requises: communeCode,code,name";
            default -> null;
        };
    }

    private Map<String, Integer> headerIndex(String headerLine) {
        Map<String, Integer> out = new java.util.HashMap<>();
        if (headerLine == null) return out;
        String[] cols = headerLine.split(",", -1);
        for (int i = 0; i < cols.length; i++) out.put(cols[i].trim().toLowerCase(), i);
        return out;
    }

    private String col(Map<String, Integer> idx, String[] cols, String... names) {
        for (String n : names) { Integer i = idx.get(n.toLowerCase()); if (i != null && i < cols.length) { String v = cols[i].trim(); if (!v.isEmpty()) return v; } }
        return null;
    }

    private boolean processImportRow(String importType, Map<String, Integer> idx, String[] cols) {
        String type = importType == null ? "" : importType.toUpperCase();
        return switch (type) {
            case "REGIONS" -> importRegion(idx, cols);
            case "DEPARTMENTS" -> importDepartment(idx, cols);
            case "COMMUNES" -> importCommune(idx, cols);
            case "VILLAGES" -> importVillage(idx, cols);
            default -> cols.length >= 2;
        };
    }

    private boolean importRegion(Map<String, Integer> idx, String[] cols) {
        String code = col(idx, cols, "code");
        String name = col(idx, cols, "name");
        if (code == null || name == null) return false;
        Region r = regionRepository.findByCode(code).orElseGet(() -> new Region(code, name));
        r.setCode(code); r.setName(name); regionRepository.save(r); return true;
    }

    private boolean importDepartment(Map<String, Integer> idx, String[] cols) {
        String regionCode = col(idx, cols, "regioncode", "region_code");
        String code = col(idx, cols, "code");
        String name = col(idx, cols, "name");
        if (regionCode == null || code == null || name == null) return false;
        Region region = regionRepository.findByCode(regionCode).orElse(null);
        if (region == null) return false;
        Department d = departmentRepository.findByRegionIdAndCode(region.getId(), code).orElseGet(() -> new Department(region, code, name));
        d.setRegion(region); d.setCode(code); d.setName(name); departmentRepository.save(d); return true;
    }

    private boolean importCommune(Map<String, Integer> idx, String[] cols) {
        String depCode = col(idx, cols, "departmentcode", "department_code");
        String code = col(idx, cols, "code");
        String name = col(idx, cols, "name");
        if (depCode == null || code == null || name == null) return false;
        Department dep = departmentRepository.findByCode(depCode).orElse(null);
        if (dep == null) return false;
        Commune c = communeRepository.findByDepartmentIdAndCode(dep.getId(), code).orElseGet(() -> new Commune(dep, code, name));
        c.setDepartment(dep); c.setCode(code); c.setName(name); communeRepository.save(c); return true;
    }

    private boolean importVillage(Map<String, Integer> idx, String[] cols) {
        String communeCode = col(idx, cols, "communecode", "commune_code");
        String code = col(idx, cols, "code");
        String name = col(idx, cols, "name");
        if (communeCode == null || code == null || name == null) return false;
        Commune commune = communeRepository.findByCode(communeCode).orElse(null);
        if (commune == null) return false;
        Village v = villageRepository.findByCommuneIdAndCode(commune.getId(), code).orElseGet(() -> new Village(commune, code, name));
        v.setCommune(commune); v.setCode(code); v.setName(name); villageRepository.save(v); return true;
    }
    private String writeJson(Object value) { try { return objectMapper.writeValueAsString(value); } catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur serialisation JSON"); } }
    private Object readJsonValue(String json) { try { return objectMapper.readValue(json == null || json.isBlank() ? "{}" : json, Object.class); } catch (Exception e) { return Map.of(); } }
    private Map<String, Object> readMap(String json) { try { return objectMapper.readValue(json == null || json.isBlank() ? "{}" : json, new TypeReference<Map<String, Object>>() {}); } catch (Exception e) { return Map.of(); } }
    private List<Object> readList(String json) { try { return objectMapper.readValue(json == null || json.isBlank() ? "[]" : json, new TypeReference<List<Object>>() {}); } catch (Exception e) { return List.of(); } }
    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> m) { Map<String, Object> out = new LinkedHashMap<>(); m.forEach((k,v) -> out.put(String.valueOf(k), v)); return out; }
}
