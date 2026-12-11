// Service applicatif M11 : services transversaux MVP.
package com.ong.se.transversal.application;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVFormat;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.identity.domain.User;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.beneficiary.domain.Beneficiary;
import com.ong.se.beneficiary.domain.BeneficiaryStatus;
import com.ong.se.indicator.domain.Indicator;
import com.ong.se.indicator.domain.IndicatorDirection;
import java.math.BigDecimal;
import java.util.Locale;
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
import com.ong.se.transversal.api.dto.ReportTemplateView;
import com.ong.se.transversal.api.dto.RiskMatrixView;
import com.ong.se.transversal.api.dto.SettingSchemaView;
import com.ong.se.transversal.api.dto.SettingView;
import com.ong.se.transversal.domain.ImportJob;
import com.ong.se.transversal.domain.JobStatus;
import com.ong.se.transversal.domain.NotificationPreference;
import com.ong.se.transversal.domain.OrganizationSetting;
import com.ong.se.transversal.domain.ReportJob;
import com.ong.se.transversal.domain.ReportTemplate;
import com.ong.se.transversal.domain.ReportShare;
import com.ong.se.transversal.domain.ReportShareAudit;
import com.ong.se.transversal.infrastructure.ImportJobRepository;
import com.ong.se.transversal.infrastructure.NotificationPreferenceRepository;
import com.ong.se.transversal.infrastructure.OrganizationSettingRepository;
import com.ong.se.transversal.infrastructure.ReportJobRepository;
import com.ong.se.transversal.infrastructure.ReportTemplateRepository;

@Service
public class TransversalService {
    private static final String NOT_FOUND = "Ressource introuvable.";

    /**
     * Cles de parametres reconnues par le front (B16). Les cles `ui.*` portent
     * les preferences d'affichage de l'organisation ; `app.name` reste le nom
     * applicatif libre utilise par les tests et exports.
     */
    private static final List<SettingSchemaView> SETTINGS_SCHEMA = List.of(
            new SettingSchemaView("ui.displayName", "string",
                    "Nom d'affichage de l'organisation dans l'interface", ""),
            new SettingSchemaView("ui.primaryColor", "string",
                    "Couleur principale de l'interface (format hexadecimale)", "#1f5fd6"),
            new SettingSchemaView("ui.timezone", "string",
                    "Fuseau horaire d'affichage (identifiant IANA)", "Africa/Niamey"),
            new SettingSchemaView("ui.dateFormat", "string",
                    "Format de date d'affichage", "dd/MM/yyyy"),
            new SettingSchemaView("ui.digest", "boolean",
                    "Activer le resume periodique par email", false),
            new SettingSchemaView("ui.logo", "string",
                    "Logo de l'organisation encode en data URL", ""),
            new SettingSchemaView("app.name", "string",
                    "Nom applicatif libre utilise dans les exports et notifications", null));

    private final OrganizationSettingRepository settingRepository;
    private final NotificationPreferenceRepository notificationRepository;
    private final ReportJobRepository reportRepository;
    private final ReportTemplateRepository reportTemplateRepository;
    private final ImportJobRepository importRepository;
    private final ProjectRefRepository projectRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final PermissionEvaluator permissionEvaluator;
    private final AuditService auditService;
    private final ObjectStorageService storageService;
    private final ObjectMapper objectMapper;
    private final RegionRepository regionRepository;
    private final DepartmentRepository departmentRepository;
    private final CommuneRepository communeRepository;
    private final VillageRepository villageRepository;
    private final com.ong.se.beneficiary.infrastructure.BeneficiaryRepository beneficiaryRepository;
    private final com.ong.se.indicator.infrastructure.IndicatorRepository indicatorRepository;
    private final com.ong.se.transversal.infrastructure.ReportShareRepository reportShareRepository;
    private final com.ong.se.transversal.infrastructure.ReportShareAuditRepository reportShareAuditRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private NotificationInboxService notificationInboxService;

    public TransversalService(OrganizationSettingRepository settingRepository, NotificationPreferenceRepository notificationRepository, ReportJobRepository reportRepository, ReportTemplateRepository reportTemplateRepository, ImportJobRepository importRepository, ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService, ObjectStorageService storageService, ObjectMapper objectMapper,
            RegionRepository regionRepository, DepartmentRepository departmentRepository, CommuneRepository communeRepository, VillageRepository villageRepository,
            PermissionEvaluator permissionEvaluator,
            com.ong.se.beneficiary.infrastructure.BeneficiaryRepository beneficiaryRepository,
            com.ong.se.indicator.infrastructure.IndicatorRepository indicatorRepository,
            com.ong.se.transversal.infrastructure.ReportShareRepository reportShareRepository,
            com.ong.se.transversal.infrastructure.ReportShareAuditRepository reportShareAuditRepository,
            org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.settingRepository = settingRepository; this.notificationRepository = notificationRepository; this.reportRepository = reportRepository; this.reportTemplateRepository = reportTemplateRepository; this.importRepository = importRepository; this.projectRepository = projectRepository; this.userRepository = userRepository; this.scopeGuard = scopeGuard; this.permissionEvaluator = permissionEvaluator; this.auditService = auditService; this.storageService = storageService; this.objectMapper = objectMapper;
        this.regionRepository = regionRepository; this.departmentRepository = departmentRepository; this.communeRepository = communeRepository; this.villageRepository = villageRepository;
        this.beneficiaryRepository = beneficiaryRepository; this.indicatorRepository = indicatorRepository; this.reportShareRepository = reportShareRepository; this.reportShareAuditRepository = reportShareAuditRepository; this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<SettingView> getSettings() {
        return settingRepository.findAllByOrderBySettingKeyAsc().stream().map(this::toSettingView).toList();
    }

    @Transactional(readOnly = true)
    public List<SettingSchemaView> getSettingsSchema() {
        return SETTINGS_SCHEMA;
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
        User user = currentUser(actor);
        if (req.projectId() != null) scopeGuard.requireProject(actor.userId(), req.projectId());
        ReportJob job = new ReportJob(req.type().trim().toUpperCase(Locale.ROOT), normalizeFormat(req.format()));
        if (req.projectId() != null) {
            ProjectRef project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            requireSameOrganization(user, project);
            job.setProject(project);
            job.setOrganization(project.getOrganization());
        } else {
            job.setOrganization(user.getOrganization());
        }
        Map<String, Object> filters = req.filters() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(req.filters());
        List<String> sections = req.sections() == null ? List.of() : req.sections().stream().filter(v -> v != null && !v.isBlank()).map(v -> v.trim().toUpperCase(Locale.ROOT)).distinct().toList();
        if (req.templateCode() != null && !req.templateCode().isBlank()) {
            ReportTemplate template = reportTemplateRepository.findByCodeIgnoreCase(req.templateCode().trim())
                    .orElseThrow(() -> new NotFoundException("Gabarit de rapport introuvable."));
            if (!template.isActive()) throw new ValidationException("templateCode", "gabarit inactif");
            if (!template.getReportType().equalsIgnoreCase(job.getReportType())) {
                throw new ValidationException("templateCode", "gabarit incompatible avec le type de rapport");
            }
            job.setTemplateCode(template.getCode());
            if (sections.isEmpty()) {
                sections = readStringList(template.getSections());
            } else {
                List<String> allowed = readStringList(template.getSections());
                for (String section : sections) {
                    if (!allowed.contains(section)) {
                        throw new ValidationException("sections", "section non autorisee pour ce gabarit: " + section);
                    }
                }
            }
            filters.put("templateCode", template.getCode());
        }
        job.setSections(writeJson(sections));
        filters.put("sections", sections);
        job.setFilters(writeJson(filters));
        job.setPeriodStart(req.periodStart()); job.setPeriodEnd(req.periodEnd());
        job.setRequestedBy(user);
        job.setStatus(JobStatus.RUNNING);
        job.setStartedAt(Instant.now());
        reportRepository.save(job);
        try {
            job.setStartedAt(Instant.now());
            if (job.getOrganization() == null && job.getRequestedBy() != null) job.setOrganization(job.getRequestedBy().getOrganization());
            byte[] bytes;
            String ext;
            String ct;
            String format = job.getFormat() == null ? "JSON" : job.getFormat().toUpperCase(Locale.ROOT);
            if ("CSV".equals(format)) {
                bytes = buildReportContent(job).getBytes(StandardCharsets.UTF_8);
                ext = "csv"; ct = "text/csv";
            } else if ("XLSX".equals(format)) {
                bytes = buildReportXlsx(job);
                ext = "xlsx"; ct = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            } else if ("PDF".equals(format)) {
                bytes = buildReportPdf(job);
                ext = "pdf"; ct = "application/pdf";
            } else {
                bytes = buildReportContent(job).getBytes(StandardCharsets.UTF_8);
                ext = "json"; ct = "application/json";
            }
            String key = "reports/report-" + job.getId() + "." + ext;
            storageService.store(key, new ByteArrayInputStream(bytes), bytes.length);
            job.setStorageKey(key); job.setFileName("report-" + job.getId() + "." + ext); job.setContentType(ct);
            job.setStatus(JobStatus.SUCCESS); job.setCompletedAt(Instant.now()); job.setExtractionDate(Instant.now()); job.setCalculationVersion("M11-V2"); job.setProgressPercent(100);
        } catch (Exception e) {
            job.setStatus(JobStatus.FAILED); job.setErrorMessage("Echec generation rapport"); job.setCompletedAt(Instant.now());
        }
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_GENERATED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    @Transactional(readOnly = true)
    public Page<ReportJobView> listReports(AuthenticatedUser actor, Pageable pageable) {
        User user = currentUser(actor);
        List<ReportJob> all = reportRepository.findAllByOrderByCreatedAtDesc(org.springframework.data.domain.Pageable.unpaged()).getContent();
        List<ReportJob> visible = all.stream().filter(j -> canReadReport(actor, user, j)).toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), visible.size());
        List<ReportJobView> content = start >= visible.size() ? List.of() : visible.subList(start, end).stream().map(this::toReportView).toList();
        return new org.springframework.data.domain.PageImpl<>(content, pageable, visible.size());
    }

    @Transactional(readOnly = true)
    public ReportJobView getReport(AuthenticatedUser actor, UUID reportId) {
        return toReportView(requireReadableReport(actor, reportId));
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
        if (notificationInboxService != null && job.getRequestedBy() != null) {
            notificationInboxService.publishToUser(job.getRequestedBy().getId(), "REPORT_PUBLISHED", "Rapport publi?", "Le rapport " + job.getId() + " a ?t? publi?.", "REPORT", job.getId());
        }
        return toReportView(job);
    }

    @Transactional(readOnly = true)
    public LoadedArtifact downloadReport(AuthenticatedUser actor, UUID reportId) {
        ReportJob job = requireReadableReport(actor, reportId);
        if (job.getStorageKey() == null || job.getStatus() == JobStatus.CANCELLED) throw new NotFoundException(NOT_FOUND);
        try {
            return new LoadedArtifact(job.getFileName(), job.getContentType() == null ? "application/octet-stream" : job.getContentType(), storageService.load(job.getStorageKey()).readAllBytes());
        } catch (NotFoundException e) { throw e; }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Echec lecture rapport"); }
    }

    @Transactional
    public ImportJobView createImport(AuthenticatedUser actor, String importType, String fileName, String csvContent, String ip, String ua) {
        byte[] bytes = csvContent == null ? new byte[0] : csvContent.getBytes(StandardCharsets.UTF_8);
        return createImportBytes(actor, importType, fileName, bytes, ip, ua);
    }

    @Transactional
    public ImportJobView createImportBytes(AuthenticatedUser actor, String importType, String fileName, byte[] bytes, String ip, String ua) {
        User user = currentUser(actor);
        String safeName = (fileName == null || fileName.isBlank()) ? "import.csv" : fileName.trim();
        String ext = extensionOf(safeName);
        if (!Set.of("csv", "xlsx", "xls").contains(ext)) throw new ValidationException("file", "Format non supporte (CSV/XLSX/XLS)");
        if (bytes == null || bytes.length == 0) throw new ValidationException("file", "Fichier vide");
        String sha = sha256(bytes);
        for (ImportJob j : importRepository.findAll()) {
            if (sha.equals(j.getFileSha256()) && importType.equalsIgnoreCase(j.getImportType()) && j.getRequestedBy() != null && actor.userId().equals(j.getRequestedBy().getId())) {
                return toImportView(j);
            }
        }
        ImportJob job = new ImportJob(importType.toUpperCase(Locale.ROOT), safeName);
        job.setRequestedBy(user);
        job.setOrganization(user.getOrganization());
        job.setFileSha256(sha);
        job.setStatus(JobStatus.RUNNING);
        job.setStartedAt(Instant.now());
        importRepository.save(job);

        List<Map<String, Object>> errors = new ArrayList<>();
        int total = 0; int accepted = 0; int rejected = 0; int warning = 0;
        try {
            List<Map<String, String>> rows = parseImportRows(bytes, ext);
            if (rows.isEmpty()) {
                errors.add(Map.of("line", 1, "status", "REJECTED", "reason", "Fichier vide ou en-tete manquant"));
                job.setStatus(JobStatus.FAILED);
            } else {
                Map<String, String> headerRow = rows.get(0);
                String headerError = validateImportHeader(importType, String.join(",", headerRow.keySet()).toLowerCase(Locale.ROOT));
                // also validate by known keys
                if (headerError != null) {
                    // try stricter map-key check
                    headerError = validateImportHeaderKeys(importType, headerRow.keySet());
                } else {
                    headerError = validateImportHeaderKeys(importType, headerRow.keySet());
                }
                if (headerError != null) {
                    errors.add(Map.of("line", 1, "status", "REJECTED", "reason", headerError));
                    rejected = Math.max(0, rows.size() - 1);
                    total = rejected;
                    job.setStatus(JobStatus.FAILED);
                } else {
                    for (int i = 1; i < rows.size(); i++) {
                        Map<String, String> row = rows.get(i);
                        if (isBlankRow(row)) continue;
                        total++;
                        try {
                            ImportRowResult result = processImportRowTyped(importType, row, user);
                            if (result.accepted()) {
                                accepted++;
                                if (result.warning() != null) { warning++; errors.add(Map.of("line", i + 1, "status", "WARNING", "reason", result.warning())); }
                            } else {
                                rejected++; errors.add(Map.of("line", i + 1, "status", "REJECTED", "reason", result.reason() == null ? "Ligne invalide" : result.reason()));
                            }
                        } catch (Exception e) {
                            rejected++; errors.add(Map.of("line", i + 1, "status", "REJECTED", "reason", safeError(e)));
                        }
                    }
                    job.setStatus(rejected > 0 && accepted == 0 ? JobStatus.FAILED : JobStatus.SUCCESS);
                }
            }
        } catch (Exception e) {
            job.setStatus(JobStatus.FAILED);
            job.setErrorMessage(safeError(e));
        }
        job.setTotalRows(total); job.setAcceptedRows(accepted); job.setRejectedRows(rejected); job.setWarningRows(warning);
        job.setErrors(writeJson(errors));
        job.setCompletedAt(Instant.now());
        job.setResultSummary(writeJson(Map.of("totalRows", total, "acceptedRows", accepted, "rejectedRows", rejected, "warningRows", warning)));
        importRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "IMPORT_CREATED", job.getStatus() == JobStatus.FAILED ? AuditService.OUTCOME_FAILURE : AuditService.OUTCOME_SUCCESS, null, "ImportJob", job.getId().toString(), ip, ua);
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
            requireReadableReport(actor, report.getId());
            String url = (report.getStatus() == JobStatus.SUCCESS || report.getStatus() == JobStatus.PUBLISHED) ? "/api/v1/reports/" + report.getId() + "/download" : null;
            return new ExportStatusView(report.getId(), report.getStatus().name(), url, report.getCompletedAt(), report.getErrorMessage());
        }
        ImportJob imp = importRepository.findById(jobId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!canReadImport(actor, imp)) throw new NotFoundException(NOT_FOUND);
        return new ExportStatusView(imp.getId(), imp.getStatus().name(), null, imp.getCompletedAt(), imp.getErrorMessage());
    }

    @Transactional
    public ImportJobView cancelImport(AuthenticatedUser actor, UUID jobId, String reason, String ip, String ua) {
        ImportJob job = importRepository.findById(jobId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!canReadImport(actor, job)) throw new NotFoundException(NOT_FOUND);
        if (job.getStatus() == JobStatus.SUCCESS || job.getStatus() == JobStatus.FAILED || job.getStatus() == JobStatus.CANCELLED) {
            throw new ApiException(ErrorCode.CONFLICT, "Import deja termine");
        }
        job.setStatus(JobStatus.CANCELLED);
        job.setCancelledAt(Instant.now());
        job.setCancelReason(reason);
        job.setCompletedAt(Instant.now());
        job.setErrorMessage(reason);
        importRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "IMPORT_CANCELLED", AuditService.OUTCOME_SUCCESS, null, "ImportJob", job.getId().toString(), ip, ua);
        return toImportView(job);
    }

    @Transactional
    public ReportJobView cancelReport(AuthenticatedUser actor, UUID reportId, String reason, String ip, String ua) {
        ReportJob job = requireReadableReport(actor, reportId);
        if (job.getStatus() == JobStatus.SUCCESS || job.getStatus() == JobStatus.FAILED || job.getStatus() == JobStatus.CANCELLED || job.getStatus() == JobStatus.PUBLISHED) {
            throw new ApiException(ErrorCode.CONFLICT, "Rapport deja termine");
        }
        job.setStatus(JobStatus.CANCELLED);
        job.setCancelledAt(Instant.now());
        job.setCancelReason(reason);
        job.setCompletedAt(Instant.now());
        job.setErrorMessage(reason);
        reportRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_CANCELLED", AuditService.OUTCOME_SUCCESS, null, "ReportJob", job.getId().toString(), ip, ua);
        return toReportView(job);
    }

    public record ReportShareView(UUID id, UUID reportId, UUID targetUserId, String targetRoleCode, String permission, Instant expiresAt, Instant revokedAt, UUID grantedBy, Instant createdAt, String note) {}
    public record ReportShareAuditView(UUID id, UUID reportId, UUID shareId, String action, UUID actorId, String details, Instant createdAt) {}

    @Transactional
    public ReportShareView shareReport(AuthenticatedUser actor, UUID reportId, UUID targetUserId, String targetRoleCode, String permission, Instant expiresAt, String note, String ip, String ua) {
        ReportJob job = requireReadableReport(actor, reportId);
        if (targetUserId == null && (targetRoleCode == null || targetRoleCode.isBlank())) throw new ValidationException("target", "Destinataire requis");
        if (targetRoleCode != null && "BAIL".equalsIgnoreCase(targetRoleCode.trim())) {
            // Explicit share allowed only as targeted role share; no global project access implied.
        }
        User granter = currentUser(actor);
        ReportShare share = new ReportShare(job);
        share.setGrantedBy(granter);
        if (targetUserId != null) share.setTargetUser(userRepository.findById(targetUserId).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        share.setTargetRoleCode(targetRoleCode == null ? null : targetRoleCode.trim().toUpperCase(Locale.ROOT));
        share.setPermission((permission == null || permission.isBlank()) ? "READ" : permission.trim().toUpperCase(Locale.ROOT));
        share.setExpiresAt(expiresAt);
        share.setNote(note);
        reportShareRepository.save(share);
        ReportShareAudit audit = new ReportShareAudit(job, "SHARED");
        audit.setReportShare(share); audit.setActor(granter);
        audit.setDetails(writeJson(Map.of("targetUserId", String.valueOf(targetUserId), "targetRoleCode", String.valueOf(share.getTargetRoleCode()), "permission", share.getPermission())));
        reportShareAuditRepository.save(audit);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_SHARED", AuditService.OUTCOME_SUCCESS, null, "ReportShare", share.getId().toString(), ip, ua);
        return toShareView(share);
    }

    @Transactional
    public ReportShareView revokeReportShare(AuthenticatedUser actor, UUID reportId, UUID shareId, String ip, String ua) {
        ReportJob job = requireReadableReport(actor, reportId);
        ReportShare share = reportShareRepository.findByIdAndReportId(shareId, reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (share.getRevokedAt() == null) {
            share.setRevokedAt(Instant.now());
            share.setRevokedBy(currentUser(actor));
            reportShareRepository.save(share);
            ReportShareAudit audit = new ReportShareAudit(job, "REVOKED");
            audit.setReportShare(share); audit.setActor(currentUser(actor)); audit.setDetails(writeJson(Map.of("shareId", String.valueOf(shareId))));
            reportShareAuditRepository.save(audit);
            auditService.record(AuditService.ACTOR_USER, actor.userId(), "REPORT_SHARE_REVOKED", AuditService.OUTCOME_SUCCESS, null, "ReportShare", share.getId().toString(), ip, ua);
        }
        return toShareView(share);
    }

    @Transactional(readOnly = true)
    public List<ReportShareView> listReportShares(AuthenticatedUser actor, UUID reportId) {
        requireReadableReport(actor, reportId);
        return reportShareRepository.findByReportIdOrderByCreatedAtDesc(reportId).stream().map(this::toShareView).toList();
    }

    @Transactional(readOnly = true)
    public List<ReportShareAuditView> listReportShareAudit(AuthenticatedUser actor, UUID reportId) {
        requireReadableReport(actor, reportId);
        return reportShareAuditRepository.findByReportIdOrderByCreatedAtDesc(reportId).stream().map(a -> new ReportShareAuditView(a.getId(), reportId, a.getReportShare()==null?null:a.getReportShare().getId(), a.getAction(), a.getActor()==null?null:a.getActor().getId(), a.getDetails(), a.getCreatedAt())).toList();
    }

    private ReportShareView toShareView(ReportShare s) {
        return new ReportShareView(s.getId(), s.getReport().getId(), s.getTargetUser()==null?null:s.getTargetUser().getId(), s.getTargetRoleCode(), s.getPermission(), s.getExpiresAt(), s.getRevokedAt(), s.getGrantedBy()==null?null:s.getGrantedBy().getId(), s.getCreatedAt(), s.getNote());
    }

    public record LoadedArtifact(String fileName, String contentType, byte[] bytes) {}

    private SettingView toSettingView(OrganizationSetting s) { return new SettingView(s.getSettingKey(), readJsonValue(s.getSettingValue()), s.getUpdatedAt()); }

    private User currentUser(AuthenticatedUser actor) { return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)); }

    private void requireSameOrganization(User user, ProjectRef project) {
        if (project.getOrganization() == null || user.getOrganization() == null
                || !project.getOrganization().getId().equals(user.getOrganization().getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    private boolean canReadReport(AuthenticatedUser actor, User user, ReportJob job) {
        if (job.getRequestedBy() != null && actor.userId().equals(job.getRequestedBy().getId())) return true;
        if (job.getOrganization() != null && user.getOrganization() != null && !job.getOrganization().getId().equals(user.getOrganization().getId())) return false;
        if (job.getProject() != null) {
            try { scopeGuard.requireProject(actor.userId(), job.getProject().getId()); return true; }
            catch (RuntimeException e) { /* fallthrough */ }
        }
        List<String> roles = List.of();
        List<com.ong.se.transversal.domain.ReportShare> shares = reportShareRepository.findActiveForUser(job.getId(), actor.userId(), roles == null ? List.of() : roles);
        if (!shares.isEmpty()) return true;
        return job.getOrganization() != null && user.getOrganization() != null
                && job.getOrganization().getId().equals(user.getOrganization().getId())
                && permissionEvaluator.hasPermission(actor.userId(), "report:read");
    }

    private ReportJob requireReadableReport(AuthenticatedUser actor, UUID reportId) {
        ReportJob job = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        User user = currentUser(actor);
        if (!canReadReport(actor, user, job)) throw new NotFoundException(NOT_FOUND);
        if (job.getProject() != null) {
            // if access came via project, scopeGuard already checked in canReadReport where applicable; keep consistent
        }
        return job;
    }
        @Transactional(readOnly = true)
    public List<ReportTemplateView> listReportTemplates(String reportType) {
        List<ReportTemplate> items = (reportType == null || reportType.isBlank())
                ? reportTemplateRepository.findByActiveTrueOrderByNameAsc()
                : reportTemplateRepository.findByReportTypeIgnoreCaseAndActiveTrueOrderByNameAsc(reportType.trim());
        return items.stream().map(this::toTemplateView).toList();
    }

    @Transactional(readOnly = true)
    public ReportTemplateView getReportTemplate(String code) {
        ReportTemplate t = reportTemplateRepository.findByCodeIgnoreCase(code == null ? "" : code.trim())
                .orElseThrow(() -> new NotFoundException("Gabarit de rapport introuvable."));
        return toTemplateView(t);
    }

    @Transactional
    public ReportTemplateView createReportTemplate(com.ong.se.transversal.api.dto.ReportTemplateRequest req) {
        String code = req.code().trim().toUpperCase(java.util.Locale.ROOT);
        if (reportTemplateRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new com.ong.se.common.error.ConflictException("Code de gabarit deja existant");
        }
        ReportTemplate t = new ReportTemplate();
        setTemplateFields(t, code, req);
        reportTemplateRepository.save(t);
        return toTemplateView(t);
    }

    @Transactional
    public ReportTemplateView updateReportTemplate(String code, com.ong.se.transversal.api.dto.ReportTemplateRequest req) {
        ReportTemplate t = reportTemplateRepository.findByCodeIgnoreCase(code == null ? "" : code.trim())
                .orElseThrow(() -> new NotFoundException("Gabarit de rapport introuvable."));
        String newCode = req.code().trim().toUpperCase(java.util.Locale.ROOT);
        if (!t.getCode().equalsIgnoreCase(newCode) && reportTemplateRepository.findByCodeIgnoreCase(newCode).isPresent()) {
            throw new com.ong.se.common.error.ConflictException("Code de gabarit deja existant");
        }
        setTemplateFields(t, newCode, req);
        reportTemplateRepository.save(t);
        return toTemplateView(t);
    }

    private void setTemplateFields(ReportTemplate t, String code, com.ong.se.transversal.api.dto.ReportTemplateRequest req) {
        t.setCode(code);
        t.setName(req.name().trim());
        t.setReportType(req.reportType().trim().toUpperCase(java.util.Locale.ROOT));
        t.setDescription(req.description());
        t.setActive(req.active() == null || req.active());
        List<String> sections = req.sections() == null ? List.of() : req.sections().stream().filter(v -> v != null && !v.isBlank()).map(v -> v.trim().toUpperCase(java.util.Locale.ROOT)).distinct().toList();
        t.setSections(writeJson(sections));
    }

    private ReportTemplateView toTemplateView(ReportTemplate t) {
        return new ReportTemplateView(t.getId(), t.getCode(), t.getName(), t.getReportType(), t.getDescription(), readStringList(t.getSections()), t.isActive());
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() { });
        } catch (Exception e) {
            return List.of();
        }
    }

    private ReportJobView toReportView(ReportJob j) {
        String url = (j.getStatus() == JobStatus.SUCCESS || j.getStatus() == JobStatus.PUBLISHED) && j.getStorageKey() != null ? "/api/v1/reports/" + j.getId() + "/download" : null;
        return new ReportJobView(j.getId(), j.getReportType(), j.getProject() == null ? null : j.getProject().getId(), j.getFormat(), j.getStatus().name(), j.getWorkflowStatus(), j.getFileName(), url, j.getPublishedAt(), j.getExtractionDate(), j.getCreatedAt(), j.getCompletedAt(), j.getErrorMessage(), j.getReviewComment(), j.getTemplateCode(), readStringList(j.getSections()));
    }
    private ImportJobView toImportView(ImportJob j) { return new ImportJobView(j.getId(), j.getImportType(), j.getStatus().name(), j.getFileName(), j.getTotalRows(), j.getAcceptedRows(), j.getRejectedRows(), j.getWarningRows(), j.getCreatedAt(), j.getCompletedAt()); }
    private boolean canReadImport(AuthenticatedUser actor, ImportJob job) {
        if (job.getRequestedBy() != null && actor.userId().equals(job.getRequestedBy().getId())) return true;
        User user = currentUser(actor);
        if (job.getOrganization() != null && user.getOrganization() != null) {
            return job.getOrganization().getId().equals(user.getOrganization().getId())
                    && permissionEvaluator.hasPermission(actor.userId(), "import:read");
        }
        return false;
    }
    private String normalizeFormat(String format) {
        if (format == null || format.isBlank()) return "JSON";
        String f = format.trim().toUpperCase(Locale.ROOT);
        return switch (f) { case "CSV", "JSON", "XLSX", "PDF" -> f; default -> throw new ValidationException("format", "Format non supporte (CSV/JSON/XLSX/PDF)"); };
    }

    private byte[] buildReportXlsx(ReportJob job) throws Exception {
        // Build rows via same logic as buildReportContent by generating JSON then flattening is complex; reuse CSV generation path
        String csv = "CSV".equalsIgnoreCase(job.getFormat()) ? buildReportContent(job) : buildReportContentAs("CSV", job);
        // parse CSV lines to XLSX
        String[] lines = csv.split("\\R");
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook(); java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            org.apache.poi.ss.usermodel.Sheet sheet = wb.createSheet("report");
            for (int i = 0; i < lines.length; i++) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(i);
                String[] cols = lines[i].split(",", -1);
                for (int c = 0; c < cols.length; c++) row.createCell(c).setCellValue(cols[c]);
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildReportPdf(ReportJob job) throws Exception {
        String text = buildReportContentAs("CSV", job);
        return simplePdf(text);
    }

    private String buildReportContentAs(String format, ReportJob job) {
        String old = job.getFormat();
        try {
            // temporarily render in requested format
            // we can't mutate format; just build accordingly
            if ("CSV".equalsIgnoreCase(format)) {
                // force CSV rendering by duplicating logic
                String type = job.getReportType() == null ? "PROJECT" : job.getReportType().toUpperCase(Locale.ROOT);
                // reuse buildReportContent but need CSV branch; easiest: call and if JSON parse not needed
            }
        } finally { /* no-op */ }
        // Simple: generate CSV content regardless
        String type = job.getReportType() == null ? "PROJECT" : job.getReportType().toUpperCase(Locale.ROOT);
        UUID projectId = job.getProject() == null ? null : job.getProject().getId();
        List<String> columns;
        List<Map<String, Object>> rows = new ArrayList<>();
        switch (type) {
            case "PROJECT" -> { columns = List.of("id","code","name","status","start_date","end_date","budget_amount","currency");
                rows.addAll(jdbcTemplate.queryForList("select id, code, name, status, start_date, end_date, budget_amount, currency from projects" + (projectId==null?"":" where id = '"+projectId+"'") + " order by code")); }
            case "INDICATORS" -> { columns = List.of("id","project_id","code","name","direction","unit","baseline_value","target_value","status");
                rows.addAll(jdbcTemplate.queryForList("select id, project_id, code, name, direction, unit, baseline_value, target_value, status from indicators" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by created_at desc limit 1000")); }
            case "REALISATIONS" -> { columns = List.of("id","indicator_id","value","period_start","period_end","status","comment");
                rows.addAll(jdbcTemplate.queryForList("select id, indicator_id, value, period_start, period_end, status, comment from indicator_realisations order by created_at desc limit 1000")); }
            case "BENEFICIARIES" -> { columns = List.of("id","full_name","gender","status","vulnerability_category","organization_id");
                String org = job.getOrganization() == null ? null : job.getOrganization().getId().toString();
                rows.addAll(jdbcTemplate.queryForList("select id, full_name, gender, status, vulnerability_category, organization_id from beneficiaries" + (org==null?"":" where organization_id = '"+org+"'") + " order by created_at desc limit 1000")); }
            case "RISKS" -> { columns = List.of("id","project_id","title","probability","impact","criticality","status");
                rows.addAll(jdbcTemplate.queryForList("select id, project_id, title, probability, impact, criticality, status from risks" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by criticality desc nulls last, created_at desc limit 1000")); }
            case "ACTIVITIES" -> { columns = List.of("id","project_id","title","status","planned_start","planned_end","progress_percent");
                rows.addAll(jdbcTemplate.queryForList("select id, project_id, title, status, planned_start, planned_end, progress_percent from project_activities" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by planned_start desc nulls last limit 1000")); }
            case "EVALUATIONS" -> { columns = List.of("id","project_id","type","status","title","start_date","end_date");
                rows.addAll(jdbcTemplate.queryForList("select id, project_id, type, status, title, start_date, end_date from evaluations" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by created_at desc limit 1000")); }
            default -> { columns = List.of("reportId","type","status","projectId","generatedAt");
                Map<String,Object> row = new LinkedHashMap<>(); row.put("reportId", String.valueOf(job.getId())); row.put("type", type); row.put("status", job.getStatus().name()); row.put("projectId", projectId==null?"":projectId.toString()); row.put("generatedAt", Instant.now().toString()); rows.add(row); }
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", columns)).append("\n");
        for (Map<String,Object> row : rows) {
            List<String> vals = new ArrayList<>();
            for (String c : columns) vals.add(csv(String.valueOf(row.getOrDefault(c, ""))));
            sb.append(String.join(",", vals)).append("\n");
        }
        return sb.toString();
    }

    private byte[] simplePdf(String text) throws Exception {
        // Minimal valid PDF with text content (Helvetica). Keeps dependency-free.
        String safe = text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").replace("\r", "");
        String[] lines = safe.split("\\n");
        StringBuilder content = new StringBuilder();
        content.append("BT /F1 9 Tf 40 800 Td 12 TL ");
        int count = 0;
        for (String line : lines) {
            if (count++ > 200) { content.append("(...) Tj T* "); break; }
            String l = line.length() > 180 ? line.substring(0, 180) : line;
            content.append("(").append(l).append(") Tj T* ");
        }
        content.append("ET");
        byte[] stream = content.toString().getBytes(StandardCharsets.ISO_8859_1);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        java.util.List<Integer> offsets = new ArrayList<>();
        out.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));
        offsets.add(out.size()); out.write("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        offsets.add(out.size()); out.write("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        offsets.add(out.size()); out.write("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        offsets.add(out.size()); out.write("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        offsets.add(out.size()); out.write(("5 0 obj << /Length " + stream.length + " >> stream\n").getBytes(StandardCharsets.ISO_8859_1));
        out.write(stream); out.write("\nendstream endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        int xref = out.size();
        out.write("xref\n0 6\n0000000000 65535 f \n".getBytes(StandardCharsets.ISO_8859_1));
        // easier rebuild offsets properly
        return simplePdfFixed(text);
    }

    private byte[] simplePdfFixed(String text) throws Exception {
        String safe = text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").replace("\r", "");
        String[] lines = safe.split("\\n");
        StringBuilder content = new StringBuilder();
        content.append("BT /F1 8 Tf 40 800 Td 10 TL ");
        int count = 0;
        for (String line : lines) {
            if (count++ > 250) { content.append("(...) Tj T* "); break; }
            String l = line;
            if (l.length() > 110) l = l.substring(0, 110);
            content.append("(").append(l).append(") Tj T* ");
        }
        content.append("ET");
        byte[] stream = content.toString().getBytes(StandardCharsets.ISO_8859_1);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        java.util.function.Consumer<String> w = s -> { try { out.write(s.getBytes(StandardCharsets.ISO_8859_1)); } catch (Exception e) { throw new RuntimeException(e); } };
        w.accept("%PDF-1.4\n");
        java.util.List<Integer> offs = new ArrayList<>();
        offs.add(out.size()); w.accept("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");
        offs.add(out.size()); w.accept("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n");
        offs.add(out.size()); w.accept("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n");
        offs.add(out.size()); w.accept("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n");
        offs.add(out.size()); w.accept("5 0 obj << /Length " + stream.length + " >> stream\n"); out.write(stream); w.accept("\nendstream endobj\n");
        int xref = out.size();
        w.accept("xref\n0 6\n");
        w.accept("0000000000 65535 f \n");
        for (int off : offs) w.accept(String.format("%010d 00000 n \n", off));
        w.accept("trailer << /Size 6 /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF");
        return out.toByteArray();
    }

    private String buildReportContent(ReportJob job) {
        String type = job.getReportType() == null ? "PROJECT" : job.getReportType().toUpperCase(Locale.ROOT);
        UUID projectId = job.getProject() == null ? null : job.getProject().getId();
        List<String> selectedSections = readStringList(job.getSections());
        List<String> columns;
        List<Map<String, Object>> rows = new ArrayList<>();
        switch (type) {
            case "PROJECT" -> {
                columns = List.of("id","code","name","status","start_date","end_date","budget_amount","currency");
                String sql = "select id, code, name, status, start_date, end_date, budget_amount, currency from projects" + (projectId==null?"":" where id = '"+projectId+"'") + " order by code";
                rows.addAll(jdbcTemplate.queryForList(sql));
            }
            case "INDICATORS" -> {
                columns = List.of("id","project_id","code","name","direction","unit","baseline_value","target_value","status");
                String sql = "select id, project_id, code, name, direction, unit, baseline_value, target_value, status from indicators" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by created_at desc limit 1000";
                rows.addAll(jdbcTemplate.queryForList(sql));
            }
            case "REALISATIONS" -> {
                columns = List.of("id","indicator_id","value","period_start","period_end","status","comment");
                rows.addAll(jdbcTemplate.queryForList("select id, indicator_id, value, period_start, period_end, status, comment from indicator_realisations order by created_at desc limit 1000"));
            }
            case "BENEFICIARIES" -> {
                columns = List.of("id","full_name","gender","status","vulnerability_category","organization_id");
                String org = job.getOrganization() == null ? null : job.getOrganization().getId().toString();
                String sql = "select id, full_name, gender, status, vulnerability_category, organization_id from beneficiaries" + (org==null?"":" where organization_id = '"+org+"'") + " order by created_at desc limit 1000";
                rows.addAll(jdbcTemplate.queryForList(sql));
            }
            case "RISKS" -> {
                columns = List.of("id","project_id","title","probability","impact","criticality","status");
                String sql = "select id, project_id, title, probability, impact, criticality, status from risks" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by criticality desc nulls last, created_at desc limit 1000";
                rows.addAll(jdbcTemplate.queryForList(sql));
            }
            case "ACTIVITIES" -> {
                columns = List.of("id","project_id","title","status","planned_start","planned_end","progress_percent");
                String sql = "select id, project_id, title, status, planned_start, planned_end, progress_percent from project_activities" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by planned_start desc nulls last limit 1000";
                rows.addAll(jdbcTemplate.queryForList(sql));
            }
            case "EVALUATIONS" -> {
                columns = List.of("id","project_id","type","status","title","start_date","end_date");
                String sql = "select id, project_id, type, status, title, start_date, end_date from evaluations" + (projectId==null?"":" where project_id = '"+projectId+"'") + " order by created_at desc limit 1000";
                rows.addAll(jdbcTemplate.queryForList(sql));
            }
            default -> {
                columns = List.of("reportId","type","status","projectId","generatedAt");
                Map<String,Object> row = new LinkedHashMap<>();
                row.put("reportId", String.valueOf(job.getId())); row.put("type", type); row.put("status", job.getStatus().name());
                row.put("projectId", projectId==null?"":projectId.toString()); row.put("generatedAt", Instant.now().toString());
                rows.add(row);
            }
        }
        if ("CSV".equalsIgnoreCase(job.getFormat())) {
            StringBuilder sb = new StringBuilder();
            sb.append(String.join(",", columns)).append("\n");
            for (Map<String,Object> row : rows) {
                List<String> vals = new ArrayList<>();
                for (String c : columns) vals.add(csv(String.valueOf(row.getOrDefault(c, ""))));
                sb.append(String.join(",", vals)).append("\n");
            }
            return sb.toString();
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("reportId", job.getId()); payload.put("type", type); payload.put("status", job.getStatus().name());
        payload.put("projectId", projectId); payload.put("filters", readMap(job.getFilters()));
        payload.put("templateCode", job.getTemplateCode());
        payload.put("sections", selectedSections);
        payload.put("periodStart", job.getPeriodStart()); payload.put("periodEnd", job.getPeriodEnd());
        payload.put("generatedAt", Instant.now().toString()); payload.put("calculationVersion", "M11-V2");
        payload.put("columns", columns); payload.put("rowCount", rows.size()); payload.put("rows", rows);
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

    private record ImportRowResult(boolean accepted, String reason, String warning) {
        static ImportRowResult ok() { return new ImportRowResult(true, null, null); }
        static ImportRowResult okWarn(String w) { return new ImportRowResult(true, null, w); }
        static ImportRowResult reject(String reason) { return new ImportRowResult(false, reason, null); }
    }

    private List<Map<String, String>> parseImportRows(byte[] bytes, String ext) throws Exception {
        if ("csv".equals(ext)) return parseCsvRows(bytes);
        return parseExcelRows(bytes);
    }

    private List<Map<String, String>> parseCsvRows(byte[] bytes) throws Exception {
        try (CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(false).setIgnoreEmptyLines(true).setTrim(true).build()
                .parse(new java.io.InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
            List<String> headers = parser.getHeaderNames();
            List<Map<String, String>> rows = new ArrayList<>();
            Map<String, String> headerMap = new LinkedHashMap<>();
            for (String h : headers) headerMap.put(normalizeHeader(h), h);
            rows.add(headerMap); // header row: normalized -> original
            for (CSVRecord record : parser) {
                Map<String, String> row = new LinkedHashMap<>();
                for (String h : headers) row.put(normalizeHeader(h), record.isMapped(h) ? record.get(h) : null);
                rows.add(row);
            }
            return rows;
        }
    }

    private List<Map<String, String>> parseExcelRows(byte[] bytes) throws Exception {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            if (workbook.getNumberOfSheets() == 0) return List.of();
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            java.util.Iterator<Row> it = sheet.iterator();
            if (!it.hasNext()) return List.of();
            Row headerRow = it.next();
            List<String> headers = new ArrayList<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) headers.add(normalizeHeader(formatter.formatCellValue(headerRow.getCell(c))));
            List<Map<String, String>> rows = new ArrayList<>();
            Map<String, String> headerMap = new LinkedHashMap<>();
            for (String h : headers) if (h != null && !h.isBlank()) headerMap.put(h, h);
            rows.add(headerMap);
            while (it.hasNext()) {
                Row r = it.next();
                if (r == null) continue;
                Map<String, String> row = new LinkedHashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    String key = headers.get(c);
                    if (key == null || key.isBlank()) continue;
                    String val = formatter.formatCellValue(r.getCell(c));
                    row.put(key, val == null ? null : val.trim());
                }
                rows.add(row);
            }
            return rows;
        }
    }

    private static String normalizeHeader(String h) {
        if (h == null) return "";
        return h.trim().toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").replace("-", "");
    }

    private static boolean isBlankRow(Map<String, String> row) {
        return row.values().stream().allMatch(v -> v == null || v.isBlank());
    }

    private static String extensionOf(String fileName) {
        int i = fileName.lastIndexOf('.');
        return i < 0 ? "" : fileName.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    private static String sha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (Exception e) { return UUID.randomUUID().toString(); }
    }

    private static String safeError(Exception e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) return "Erreur de traitement";
        return msg.length() > 300 ? msg.substring(0, 300) : msg;
    }

    private String validateImportHeaderKeys(String importType, java.util.Set<String> keys) {
        java.util.Set<String> k = new java.util.HashSet<>();
        for (String s : keys) k.add(normalizeHeader(s));
        return switch (importType == null ? "" : importType.toUpperCase(Locale.ROOT)) {
            case "PROJECTS" -> (k.contains("code") && k.contains("name")) ? null : "Colonnes requises: code,name";
            case "BENEFICIARIES" -> (k.contains("fullname") || k.contains("name") || k.contains("nom")) ? null : "Colonnes requises: fullName/name";
            case "INDICATORS" -> (k.contains("code") && (k.contains("name") || k.contains("nom") || k.contains("indicator") || k.contains("indicateur")) && (k.contains("projectcode") || k.contains("project_code") || k.contains("codeprojet"))) ? null : "Colonnes requises: projectCode,code,name";
            case "REGIONS" -> (k.contains("code") && k.contains("name")) ? null : "Colonnes requises: code,name";
            case "DEPARTMENTS" -> (k.contains("code") && k.contains("name") && (k.contains("regioncode") || k.contains("region"))) ? null : "Colonnes requises: regionCode,code,name";
            case "COMMUNES" -> (k.contains("code") && k.contains("name") && (k.contains("departmentcode") || k.contains("department"))) ? null : "Colonnes requises: departmentCode,code,name";
            case "VILLAGES" -> (k.contains("code") && k.contains("name") && (k.contains("communecode") || k.contains("commune"))) ? null : "Colonnes requises: communeCode,code,name";
            default -> null;
        };
    }

    private ImportRowResult processImportRowTyped(String importType, Map<String, String> row, User actor) {
        String type = importType == null ? "" : importType.toUpperCase(Locale.ROOT);
        return switch (type) {
            case "REGIONS" -> importRegionRow(row);
            case "DEPARTMENTS" -> importDepartmentRow(row);
            case "COMMUNES" -> importCommuneRow(row);
            case "VILLAGES" -> importVillageRow(row);
            case "PROJECTS" -> importProjectRow(row, actor);
            case "BENEFICIARIES" -> importBeneficiaryRow(row, actor);
            case "INDICATORS" -> importIndicatorRow(row, actor);
            default -> ImportRowResult.reject("Type d'import non supporte");
        };
    }

    private static String col(Map<String, String> row, String... names) {
        for (String n : names) {
            String v = row.get(normalizeHeader(n));
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }

    private ImportRowResult importRegionRow(Map<String, String> row) {
        String code = col(row, "code"); String name = col(row, "name");
        if (code == null || name == null) return ImportRowResult.reject("code/name requis");
        Region r = regionRepository.findByCode(code).orElseGet(() -> new Region(code, name));
        r.setCode(code); r.setName(name); regionRepository.save(r);
        return ImportRowResult.ok();
    }
    private ImportRowResult importDepartmentRow(Map<String, String> row) {
        String regionCode = col(row, "regionCode", "region_code", "region");
        String code = col(row, "code"); String name = col(row, "name");
        if (regionCode == null || code == null || name == null) return ImportRowResult.reject("regionCode/code/name requis");
        Region region = regionRepository.findByCode(regionCode).orElse(null);
        if (region == null) return ImportRowResult.reject("Region introuvable: " + regionCode);
        Department d = departmentRepository.findByRegionIdAndCode(region.getId(), code).orElseGet(() -> new Department(region, code, name));
        d.setRegion(region); d.setCode(code); d.setName(name); departmentRepository.save(d);
        return ImportRowResult.ok();
    }
    private ImportRowResult importCommuneRow(Map<String, String> row) {
        String depCode = col(row, "departmentCode", "department_code", "department");
        String code = col(row, "code"); String name = col(row, "name");
        if (depCode == null || code == null || name == null) return ImportRowResult.reject("departmentCode/code/name requis");
        Department dep = departmentRepository.findByCode(depCode).orElse(null);
        if (dep == null) return ImportRowResult.reject("Departement introuvable: " + depCode);
        Commune c = communeRepository.findByDepartmentIdAndCode(dep.getId(), code).orElseGet(() -> new Commune(dep, code, name));
        c.setDepartment(dep); c.setCode(code); c.setName(name); communeRepository.save(c);
        return ImportRowResult.ok();
    }
    private ImportRowResult importVillageRow(Map<String, String> row) {
        String communeCode = col(row, "communeCode", "commune_code", "commune");
        String code = col(row, "code"); String name = col(row, "name");
        if (communeCode == null || code == null || name == null) return ImportRowResult.reject("communeCode/code/name requis");
        Commune commune = communeRepository.findByCode(communeCode).orElse(null);
        if (commune == null) return ImportRowResult.reject("Commune introuvable: " + communeCode);
        Village v = villageRepository.findByCommuneIdAndCode(commune.getId(), code).orElseGet(() -> new Village(commune, code, name));
        v.setCommune(commune); v.setCode(code); v.setName(name); villageRepository.save(v);
        return ImportRowResult.ok();
    }

    private ImportRowResult importProjectRow(Map<String, String> row, User actor) {
        String code = col(row, "code");
        String name = col(row, "name", "nom", "title");
        if (code == null || name == null) return ImportRowResult.reject("code/name requis");
        if (code.length() > 50) return ImportRowResult.reject("code trop long");
        ProjectRef existing = projectRepository.findByOrganizationIdAndCode(actor.getOrganization().getId(), code).orElse(null);
        ProjectRef p = existing != null ? existing : new ProjectRef(actor.getOrganization(), code, name);
        p.setCode(code);
        p.setName(name);
        String desc = col(row, "description"); if (desc != null) p.setDescription(desc);
        String status = col(row, "status");
        if (status != null) {
            try { p.setStatus(com.ong.se.project.domain.ProjectStatus.valueOf(status.trim().toUpperCase(Locale.ROOT))); }
            catch (Exception e) { return ImportRowResult.reject("Statut projet invalide: " + status); }
        }
        String start = col(row, "startDate", "start_date", "dateDebut");
        String end = col(row, "endDate", "end_date", "dateFin");
        try {
            if (start != null) p.setStartDate(LocalDate.parse(start));
            if (end != null) p.setEndDate(LocalDate.parse(end));
        } catch (Exception e) { return ImportRowResult.reject("Date invalide (format ISO attendu)"); }
        if (p.getCreatedBy() == null) p.setCreatedBy(actor);
        projectRepository.save(p);
        return existing == null ? ImportRowResult.ok() : ImportRowResult.okWarn("Projet existant mis a jour (code=" + code + ")");
    }

    private ImportRowResult importBeneficiaryRow(Map<String, String> row, User actor) {
        String fullName = col(row, "fullName", "fullname", "name", "nom");
        if (fullName == null) return ImportRowResult.reject("fullName/name requis");
        String nationalId = col(row, "nationalIdRef", "nationalid", "national_id_ref", "matricule");
        Beneficiary b = null;
        if (nationalId != null) {
            b = beneficiaryRepository.findAll().stream()
                    .filter(x -> x.getOrganization() != null && actor.getOrganization().getId().equals(x.getOrganization().getId()))
                    .filter(x -> nationalId.equalsIgnoreCase(x.getNationalIdRef()))
                    .findFirst().orElse(null);
        }
        boolean updated = b != null;
        if (b == null) b = new Beneficiary(actor.getOrganization(), fullName);
        b.setFullName(fullName);
        if (nationalId != null) b.setNationalIdRef(nationalId);
        String gender = col(row, "gender", "sexe"); if (gender != null) b.setGender(gender);
        String phone = col(row, "phone", "telephone"); if (phone != null) b.setPhone(phone);
        String status = col(row, "status"); if (status != null) {
            try { b.setStatus(BeneficiaryStatus.valueOf(status.trim().toUpperCase(Locale.ROOT))); } catch (Exception e) { return ImportRowResult.reject("Statut beneficiaire invalide"); }
        }
        String birth = col(row, "birthDate", "birth_date", "dateNaissance");
        if (birth != null) {
            try { b.setBirthDate(LocalDate.parse(birth)); } catch (Exception e) { return ImportRowResult.reject("Date de naissance invalide"); }
        }
        String age = col(row, "age", "ageYears");
        if (age != null) {
            try { b.setAgeYears(Integer.parseInt(age)); } catch (Exception e) { return ImportRowResult.reject("Age invalide"); }
        }
        beneficiaryRepository.save(b);
        return updated ? ImportRowResult.okWarn("Beneficiaire existant mis a jour (nationalIdRef=" + nationalId + ")") : ImportRowResult.ok();
    }

    private ImportRowResult importIndicatorRow(Map<String, String> row, User actor) {
        String name = col(row, "name", "nom", "indicator", "indicateur");
        String projectCode = col(row, "projectCode", "project_code", "codeProjet");
        if (name == null) return ImportRowResult.reject("name requis");
        if (projectCode == null) return ImportRowResult.reject("projectCode requis pour l'indicateur");
        ProjectRef project = projectRepository.findByOrganizationIdAndCode(actor.getOrganization().getId(), projectCode).orElse(null);
        if (project == null) return ImportRowResult.reject("Projet introuvable: " + projectCode);
        String code = col(row, "code");
        if (code == null || code.isBlank()) return ImportRowResult.reject("code indicateur requis (cle metier projet+code)");
        String finalCode = code;
        Indicator existing = indicatorRepository.findAll().stream()
                .filter(i -> i.getProject() != null && project.getId().equals(i.getProject().getId()))
                .filter(i -> finalCode.equalsIgnoreCase(i.getCode()))
                .findFirst().orElse(null);
        Indicator ind = existing != null ? existing : new Indicator(project, finalCode, name);
        ind.setCode(finalCode);
        String unit = col(row, "unit", "unite"); if (unit != null) ind.setUnit(unit);
        String direction = col(row, "direction"); if (direction != null) {
            try { ind.setDirection(IndicatorDirection.valueOf(direction.trim().toUpperCase(Locale.ROOT))); } catch (Exception e) { /* ignore */ }
        }
        String baseline = col(row, "baseline", "baselineValue");
        if (baseline != null) { try { ind.setBaseline(new BigDecimal(baseline)); } catch (Exception e) { return ImportRowResult.reject("baseline invalide"); } }
        indicatorRepository.save(ind);
        return existing == null ? ImportRowResult.ok() : ImportRowResult.okWarn("Indicateur existant mis a jour (code=" + code + ")");
    }

    private String writeJson(Object value) { try { return objectMapper.writeValueAsString(value); } catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Erreur serialisation JSON"); } }
    private Object readJsonValue(String json) { try { return objectMapper.readValue(json == null || json.isBlank() ? "{}" : json, Object.class); } catch (Exception e) { return Map.of(); } }
    private Map<String, Object> readMap(String json) { try { return objectMapper.readValue(json == null || json.isBlank() ? "{}" : json, new TypeReference<Map<String, Object>>() {}); } catch (Exception e) { return Map.of(); } }
    private List<Object> readList(String json) { try { return objectMapper.readValue(json == null || json.isBlank() ? "[]" : json, new TypeReference<List<Object>>() {}); } catch (Exception e) { return List.of(); } }
    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> m) { Map<String, Object> out = new LinkedHashMap<>(); m.forEach((k,v) -> out.put(String.valueOf(k), v)); return out; }
}
