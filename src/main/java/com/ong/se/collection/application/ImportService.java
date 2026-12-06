// Service applicatif M4 : import reel CSV/Excel des collectes (BF-M4-07).
package com.ong.se.collection.application;

import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.ong.se.audit.AuditService;
import com.ong.se.collection.api.dto.*;
import com.ong.se.collection.domain.FormEntity;
import com.ong.se.collection.domain.FormVersionEntity;
import com.ong.se.collection.domain.ImportJobEntity;
import com.ong.se.collection.infrastructure.FormRepository;
import com.ong.se.collection.infrastructure.FormVersionRepository;
import com.ong.se.collection.infrastructure.CollectionImportJobRepository;
import com.ong.se.collection.infrastructure.SubmissionRepository;
import com.ong.se.common.error.*;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class ImportService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("csv", "xlsx", "xls");
    private final FormRepository formRepository;
    private final FormVersionRepository formVersionRepository;
    private final SubmissionRepository submissionRepository;
    private final CollectionImportJobRepository importJobRepository;
    private final UserRepository userRepository;
    private final SubmissionService submissionService;
    private final ScopeGuard scopeGuard;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate rowTransaction;

    public ImportService(FormRepository formRepository, FormVersionRepository formVersionRepository,
                         SubmissionRepository submissionRepository, CollectionImportJobRepository importJobRepository,
                         UserRepository userRepository, SubmissionService submissionService, ScopeGuard scopeGuard,
                         AuditService auditService, ObjectMapper objectMapper, PlatformTransactionManager transactionManager) {
        this.formRepository = formRepository;
        this.formVersionRepository = formVersionRepository;
        this.submissionRepository = submissionRepository;
        this.importJobRepository = importJobRepository;
        this.userRepository = userRepository;
        this.submissionService = submissionService;
        this.scopeGuard = scopeGuard;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.rowTransaction = new TransactionTemplate(transactionManager);
        this.rowTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // Transaction englobante requise par AuditService (propagation MANDATORY). Chaque ligne est traitee dans
    // une transaction REQUIRES_NEW : strategie de traitement partiel documentee (les lignes valides sont conservees).
    @Transactional
    public ImportJobView importCollections(AuthenticatedUser actor, MultipartFile file, UUID formId, UUID formVersionId,
                                           UUID projectId, String ip, String ua) {
        if (file == null || file.isEmpty()) throw new ValidationException("file", "fichier requis");
        if (formId == null) throw new ValidationException("formId", "requis");
        String filename = file.getOriginalFilename() == null ? "import" : file.getOriginalFilename();
        String extension = extension(filename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) throw new ValidationException("file", "format accepté : CSV, XLSX ou XLS");

        FormEntity form = formRepository.findById(formId).orElseThrow(() -> new NotFoundException("Formulaire introuvable."));
        UUID resolvedProjectId = projectId == null ? form.getProject().getId() : projectId;
        if (!resolvedProjectId.equals(form.getProject().getId())) throw new ValidationException("projectId", "incohérent avec le formulaire");
        scopeGuard.requireProject(actor.userId(), resolvedProjectId);

        FormVersionEntity version = resolveVersion(form, formVersionId);
        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (Exception e) { throw new ApiException(ErrorCode.BAD_REQUEST, "Fichier illisible."); }
        String sha = sha256(bytes);

        Optional<ImportJobEntity> previous = importJobRepository.findByFileSha256AndFormIdAndCreatedById(sha, form.getId(), actor.userId());
        if (previous.isPresent()) return toView(previous.get(), true);

        ImportJobEntity job = new ImportJobEntity(sha, filename, form.getId(), resolvedProjectId, userRepository.findById(actor.userId()).orElse(null));

        List<Map<String, String>> rows;
        try {
            rows = parse(file, bytes, extension);
        } catch (ValidationException e) {
            job.setStatus("FAILED");
            job.setErrorRows(1);
            job.setErrorsJson(writeErrors(List.of(new ImportErrorItem(1, e.getMessage()))));
            job.setFinishedAt(Instant.now());
            // Transaction separee : le rapport FAILED doit survivre au 400 (la transaction englobante est annulee).
            rowTransaction.executeWithoutResult(status -> importJobRepository.save(job));
            throw e;
        }
        importJobRepository.save(job);

        int imported = 0, duplicates = 0, errors = 0;
        List<ImportErrorItem> errorItems = new ArrayList<>();
        Set<UUID> seenClientUuids = new HashSet<>();
        int rowNumber = 1;
        for (Map<String, String> row : rows) {
            rowNumber++;
            try {
                String rawClientUuid = value(row, "clientUuid");
                if (rawClientUuid == null || rawClientUuid.isBlank()) throw new ValidationException("clientUuid", "requis");
                UUID clientUuid;
                try { clientUuid = UUID.fromString(rawClientUuid.trim()); }
                catch (Exception e) { throw new ValidationException("clientUuid", "UUID invalide"); }
                if (!seenClientUuids.add(clientUuid)) { duplicates++; continue; }
                Optional<com.ong.se.collection.domain.SubmissionEntity> existing = submissionRepository.findByClientUuid(clientUuid);
                if (existing.isPresent()) {
                    if (existing.get().getProject().getId().equals(resolvedProjectId)) { duplicates++; continue; }
                    throw new ValidationException("clientUuid", "déjà utilisé");
                }
                CreateSubmissionRequest request = toRequest(row, form, version, resolvedProjectId, clientUuid);
                rowTransaction.executeWithoutResult(status -> {
                    SubmissionView created = submissionService.create(actor, request, ip, ua);
                    submissionService.submit(actor, created.id(), ip, ua);
                });
                imported++;
            } catch (ApiException e) {
                errors++;
                errorItems.add(new ImportErrorItem(rowNumber, messageOf(e)));
            } catch (Exception e) {
                errors++;
                errorItems.add(new ImportErrorItem(rowNumber, "Erreur de traitement de la ligne."));
            }
        }
        job.setTotalRows(rows.size());
        job.setImportedRows(imported);
        job.setDuplicateRows(duplicates);
        job.setErrorRows(errors);
        job.setErrorsJson(writeErrors(errorItems));
        job.setStatus("COMPLETED");
        job.setFinishedAt(Instant.now());
        importJobRepository.save(job);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "COLLECTIONS_IMPORTED", AuditService.OUTCOME_SUCCESS, null, "IMPORT_JOB", job.getId().toString(), null, null, ip, ua);
        return toView(job, false);
    }

    @Transactional(readOnly = true)
    public ImportJobView get(AuthenticatedUser actor, UUID jobId) {
        ImportJobEntity job = importJobRepository.findById(jobId).orElseThrow(() -> new NotFoundException("Import introuvable."));
        boolean creator = job.getCreatedBy() != null && job.getCreatedBy().getId().equals(actor.userId());
        if (!creator) scopeGuard.requireProject(actor.userId(), job.getProjectId());
        return toView(job, false);
    }

    private FormVersionEntity resolveVersion(FormEntity form, UUID formVersionId) {
        if (formVersionId != null) {
            FormVersionEntity version = formVersionRepository.findById(formVersionId).orElseThrow(() -> new NotFoundException("Version de formulaire introuvable."));
            if (!version.getForm().getId().equals(form.getId())) throw new ValidationException("formVersionId", "n'appartient pas au formulaire");
            return version;
        }
        if (form.getPublishedVersion() == null) throw new ConflictException("Formulaire non publié : import impossible.");
        return form.getPublishedVersion();
    }

    private CreateSubmissionRequest toRequest(Map<String, String> row, FormEntity form, FormVersionEntity version,
                                              UUID projectId, UUID clientUuid) {
        String payload = value(row, "payload");
        if (payload == null || payload.isBlank()) payload = "{}";
        payload = payload.trim();
        if (payload.startsWith("[")) payload = "{\"answers\":" + payload + "}";
        BigDecimal latitude = decimal(value(row, "latitude"), "latitude");
        BigDecimal longitude = decimal(value(row, "longitude"), "longitude");
        LocalDate collectionDate = date(value(row, "collectionDate"));
        UUID assignedTo = uuid(value(row, "assignedTo"), "assignedTo");
        UUID zoneId = uuid(value(row, "zoneId"), "zoneId");
        UUID beneficiaryId = uuid(value(row, "beneficiaryId"), "beneficiaryId");
        String respondentType = value(row, "respondentType");
        String respondentRef = value(row, "respondentRef");
        return new CreateSubmissionRequest(form.getId(), clientUuid, null, version.getId(), payload, latitude, longitude,
                null, assignedTo, zoneId, collectionDate, respondentType, respondentRef, beneficiaryId);
    }

    private List<Map<String, String>> parse(MultipartFile file, byte[] bytes, String extension) {
        try {
            if ("csv".equals(extension)) return parseCsv(bytes);
            return parseExcel(bytes);
        } catch (ValidationException e) {
            throw e;
        } catch (Exception e) {
            throw new ValidationException("file", "fichier corrompu ou illisible");
        }
    }

    private List<Map<String, String>> parseCsv(byte[] bytes) throws Exception {
        try (CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true).setTrim(true).build()
                .parse(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
            Map<String, String> canonical = canonicalHeaders(parser.getHeaderNames());
            requireColumns(canonical);
            List<Map<String, String>> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                Map<String, String> row = new LinkedHashMap<>();
                for (Map.Entry<String, String> header : canonical.entrySet()) {
                    try { row.put(header.getValue(), record.get(header.getKey())); }
                    catch (Exception ignored) { row.put(header.getValue(), null); }
                }
                if (row.values().stream().allMatch(v -> v == null || v.isBlank())) continue;
                rows.add(row);
            }
            return rows;
        }
    }

    private List<Map<String, String>> parseExcel(byte[] bytes) throws Exception {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            if (workbook.getNumberOfSheets() == 0) throw new ValidationException("file", "classeur vide");
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) throw new ValidationException("file", "en-tête manquant");
            List<String> rawHeaders = new ArrayList<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) rawHeaders.add(formatter.formatCellValue(headerRow.getCell(c)));
            Map<String, String> canonical = canonicalHeaders(rawHeaders);
            requireColumns(canonical);
            List<Map<String, String>> rows = new ArrayList<>();
            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> values = new LinkedHashMap<>();
                for (Map.Entry<String, String> header : canonical.entrySet()) {
                    int index = rawHeaders.indexOf(header.getKey());
                    Cell cell = index < 0 ? null : row.getCell(index);
                    values.put(header.getValue(), cell == null ? null : formatter.formatCellValue(cell));
                }
                if (values.values().stream().allMatch(v -> v == null || v.isBlank())) continue;
                rows.add(values);
            }
            return rows;
        }
    }

    private Map<String, String> canonicalHeaders(List<String> headers) {
        Map<String, String> canonical = new LinkedHashMap<>();
        for (String header : headers) {
            if (header == null) continue;
            String key = header.trim();
            String normalized = normalizeHeader(key);
            String target = switch (normalized) {
                case "clientuuid", "uuidclient", "identifiantunique" -> "clientUuid";
                case "payloadjson", "payload", "answers", "reponses", "reponse" -> "payload";
                case "latitude", "lat" -> "latitude";
                case "longitude", "lng", "lon" -> "longitude";
                case "collectiondate", "datecollecte", "date" -> "collectionDate";
                case "respondenttype", "typerepondant" -> "respondentType";
                case "respondentref", "repondant", "referenceRepondant" -> "respondentRef";
                case "assignedto", "agent", "agentid" -> "assignedTo";
                case "zoneid", "zone" -> "zoneId";
                case "beneficiaryid", "beneficiaire", "beneficiary" -> "beneficiaryId";
                default -> null;
            };
            if (target != null) canonical.put(key, target);
        }
        return canonical;
    }

    private void requireColumns(Map<String, String> canonical) {
        Collection<String> values = canonical.values();
        if (!values.contains("clientUuid")) throw new ValidationException("file", "colonne obligatoire manquante : clientUuid");
        if (!values.contains("payload")) throw new ValidationException("file", "colonne obligatoire manquante : payloadJson");
    }

    private static String normalizeHeader(String value) {
        return value.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "").replace(" ", "");
    }

    private static String value(Map<String, String> row, String key) {
        String value = row.get(key);
        return value == null ? null : value.trim();
    }

    private static UUID uuid(String value, String field) {
        if (value == null || value.isBlank()) return null;
        try { return UUID.fromString(value.trim()); }
        catch (Exception e) { throw new ValidationException(field, "UUID invalide"); }
    }

    private static BigDecimal decimal(String value, String field) {
        if (value == null || value.isBlank()) return null;
        try { return new BigDecimal(value.trim()); }
        catch (Exception e) { throw new ValidationException(field, "nombre invalide"); }
    }

    private static LocalDate date(String value) {
        if (value == null || value.isBlank()) return null;
        try { return LocalDate.parse(value.trim()); }
        catch (Exception e) { throw new ValidationException("collectionDate", "date ISO attendue (AAAA-MM-JJ)"); }
    }

    private static String messageOf(ApiException e) {
        if (e.fieldErrors() != null && !e.fieldErrors().isEmpty()) {
            return e.fieldErrors().stream().map(f -> f.field() + ": " + f.message()).reduce((a, b) -> a + "; " + b).orElse(e.getMessage());
        }
        return e.getMessage();
    }

    private String writeErrors(List<ImportErrorItem> errors) {
        try { return objectMapper.writeValueAsString(errors); }
        catch (Exception e) { return "[]"; }
    }

    private List<ImportErrorItem> readErrors(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<List<ImportErrorItem>>() {}); }
        catch (Exception e) { return List.of(); }
    }

    private ImportJobView toView(ImportJobEntity job, boolean duplicateFile) {
        return new ImportJobView(job.getId(), job.getFilename(), job.getFormId(), job.getProjectId(), job.getStatus(),
                job.getTotalRows(), job.getImportedRows(), job.getDuplicateRows(), job.getErrorRows(), readErrors(job.getErrorsJson()),
                duplicateFile, job.getCreatedAt(), job.getFinishedAt());
    }

    private static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String sha256(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception e) { throw new ApiException(ErrorCode.INTERNAL_ERROR, "Échec du calcul de l'empreinte."); }
    }
}
