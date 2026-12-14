// Service applicatif M8 : beneficiaires, menages, inscriptions, interventions,
// doublons, fusion, historique, comptages et exports.
package com.ong.se.beneficiary.application;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.beneficiary.api.dto.BeneficiaryHistoryView;
import com.ong.se.beneficiary.api.dto.BeneficiaryProjectRequest;
import com.ong.se.beneficiary.api.dto.BeneficiaryProjectView;
import com.ong.se.beneficiary.api.dto.BeneficiaryTimelineView;
import com.ong.se.beneficiary.api.dto.BeneficiaryView;
import com.ong.se.beneficiary.api.dto.CreateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.CreateHouseholdRequest;
import com.ong.se.beneficiary.api.dto.CreateInterventionRequest;
import com.ong.se.beneficiary.api.dto.DuplicateCandidateView;
import com.ong.se.beneficiary.api.dto.DuplicateCaseView;
import com.ong.se.beneficiary.api.dto.DuplicateCheckRequest;
import com.ong.se.beneficiary.api.dto.DuplicateSignalRequest;
import com.ong.se.beneficiary.api.dto.HouseholdLineageView;
import com.ong.se.beneficiary.api.dto.HouseholdMemberRequest;
import com.ong.se.beneficiary.api.dto.HouseholdMemberView;
import com.ong.se.beneficiary.api.dto.HouseholdTimelineView;
import com.ong.se.beneficiary.api.dto.HouseholdView;
import com.ong.se.beneficiary.api.dto.InterventionView;
import com.ong.se.beneficiary.api.dto.MergeBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.RejectInterventionRequest;
import com.ong.se.beneficiary.api.dto.ResolveDuplicateRequest;
import com.ong.se.beneficiary.api.dto.SplitHouseholdRequest;
import com.ong.se.beneficiary.api.dto.SplitHouseholdResult;
import com.ong.se.beneficiary.api.dto.StatusUpdateRequest;
import com.ong.se.beneficiary.api.dto.TransferMemberRequest;
import com.ong.se.beneficiary.api.dto.UniqueBeneficiaryStatsView;
import com.ong.se.beneficiary.api.dto.UpdateBeneficiaryProjectRequest;
import com.ong.se.beneficiary.api.dto.UpdateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.UpdateInterventionRequest;
import com.ong.se.beneficiary.domain.Beneficiary;
import com.ong.se.beneficiary.domain.BeneficiaryHistory;
import com.ong.se.beneficiary.domain.BeneficiaryHistorySubjectType;
import com.ong.se.beneficiary.domain.BeneficiaryProject;
import com.ong.se.beneficiary.domain.BeneficiaryStatus;
import com.ong.se.beneficiary.domain.BeneficiaryType;
import com.ong.se.beneficiary.domain.DirectIndirect;
import com.ong.se.beneficiary.domain.DuplicateCase;
import com.ong.se.beneficiary.domain.DuplicateCaseStatus;
import com.ong.se.beneficiary.domain.DuplicateResolution;
import com.ong.se.beneficiary.domain.EnrollmentStatus;
import com.ong.se.beneficiary.domain.Household;
import com.ong.se.beneficiary.domain.HouseholdLineage;
import com.ong.se.beneficiary.domain.HouseholdMember;
import com.ong.se.beneficiary.domain.HouseholdStatus;
import com.ong.se.beneficiary.domain.Intervention;
import com.ong.se.beneficiary.domain.InterventionStatus;
import com.ong.se.beneficiary.domain.VulnerabilityCategory;
import com.ong.se.beneficiary.infrastructure.BeneficiaryHistoryRepository;
import com.ong.se.beneficiary.infrastructure.BeneficiaryProjectRepository;
import com.ong.se.beneficiary.infrastructure.BeneficiaryRepository;
import com.ong.se.beneficiary.infrastructure.DuplicateCaseRepository;
import com.ong.se.beneficiary.infrastructure.HouseholdLineageRepository;
import com.ong.se.beneficiary.infrastructure.HouseholdMemberRepository;
import com.ong.se.beneficiary.infrastructure.HouseholdRepository;
import com.ong.se.beneficiary.infrastructure.InterventionRepository;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class BeneficiaryService {

    private com.ong.se.project.application.ProjectPeriod period;

    /** Cohérence des dates avec la période du projet. */
    @org.springframework.beans.factory.annotation.Autowired
    void setPeriod(com.ong.se.project.application.ProjectPeriod period) {
        this.period = period;
    }

    private static final String NOT_FOUND = "Ressource introuvable.";
    private static final String MASKED_NAME = "***";
    private static final int MIN_DUPLICATE_SCORE = 30;
    private static final int PERSIST_DUPLICATE_SCORE = 40;
    private static final int MAX_EXPORT_ROWS = 5000;
    private static final Set<String> RELATIONSHIPS = Set.of(
            "HEAD", "SPOUSE", "CHILD", "PARENT", "SIBLING", "GRANDCHILD", "OTHER", "MEMBER");

    private static final List<String> COUNTING_RULES = List.of(
            "Comptage par DISTINCT sur l union des inscriptions actives et des interventions validees ; "
                    + "aucune somme d interventions, d activites ou de projets.",
            "Un individu present a la fois en direct et en indirect est compte une seule fois en direct.",
            "Les membres actifs d un menage ayant une intervention validee sont comptes indirects, "
                    + "puis dedupliques avec les individus deja comptes.",
            "Les interventions DRAFT, SUBMITTED et REJECTED sont exclues du comptage.",
            "Les beneficiaires fusionnes (status MERGED) sont exclus ; leurs references actives sont "
                    + "reaffectees au survivant sans supprimer l historique.");

    private final BeneficiaryRepository beneficiaryRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final HouseholdLineageRepository lineageRepository;
    private final BeneficiaryProjectRepository beneficiaryProjectRepository;
    private final InterventionRepository interventionRepository;
    private final DuplicateCaseRepository duplicateCaseRepository;
    private final BeneficiaryHistoryRepository historyRepository;
    private final ProjectRefRepository projectRepository;
    private final ProjectActivityRepository activityRepository;
    private final ProjectZoneRepository zoneRepository;
    private final VillageRepository villageRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final PermissionEvaluator permissionEvaluator;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    private final com.ong.se.document.application.EvidenceGuard evidenceGuard;

    public BeneficiaryService(BeneficiaryRepository beneficiaryRepository, HouseholdRepository householdRepository,
            HouseholdMemberRepository memberRepository, HouseholdLineageRepository lineageRepository,
            BeneficiaryProjectRepository beneficiaryProjectRepository, InterventionRepository interventionRepository,
            DuplicateCaseRepository duplicateCaseRepository, BeneficiaryHistoryRepository historyRepository,
            ProjectRefRepository projectRepository, ProjectActivityRepository activityRepository,
            ProjectZoneRepository zoneRepository, VillageRepository villageRepository, UserRepository userRepository,
            ScopeGuard scopeGuard, PermissionEvaluator permissionEvaluator, AuditService auditService,
            ObjectMapper objectMapper,
            com.ong.se.document.application.EvidenceGuard evidenceGuard) {
        this.evidenceGuard = evidenceGuard;
        this.beneficiaryRepository = beneficiaryRepository;
        this.householdRepository = householdRepository;
        this.memberRepository = memberRepository;
        this.lineageRepository = lineageRepository;
        this.beneficiaryProjectRepository = beneficiaryProjectRepository;
        this.interventionRepository = interventionRepository;
        this.duplicateCaseRepository = duplicateCaseRepository;
        this.historyRepository = historyRepository;
        this.projectRepository = projectRepository;
        this.activityRepository = activityRepository;
        this.zoneRepository = zoneRepository;
        this.villageRepository = villageRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.permissionEvaluator = permissionEvaluator;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    // ---------------------------------------------------------------------
    // Individus
    // ---------------------------------------------------------------------

    @Transactional
    public BeneficiaryView createBeneficiary(AuthenticatedUser actor, CreateBeneficiaryRequest req, String ip,
            String ua) {
        User user = currentUser(actor);
        validateIdentity(req.birthDate(), req.ageYears());
        Beneficiary beneficiary = new Beneficiary(user.getOrganization(), req.fullName().trim());
        applyBeneficiary(beneficiary, actor, req.birthDate(), req.ageYears(), req.gender(), req.phone(),
                req.nationalIdRef(), req.villageId(), req.vulnerabilityCategory(), req.vulnerabilityNotes(), true);
        beneficiaryRepository.save(beneficiary);
        recordHistory(user.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                beneficiary.getId(), "CREATED", Map.of("status", beneficiary.getStatus().name()));
        audit(actor, "BENEFICIARY_CREATED", "Beneficiary", beneficiary.getId().toString(), ip, ua);
        return toBeneficiaryView(actor, beneficiary);
    }

    @Transactional(readOnly = true)
    public Page<BeneficiaryView> listBeneficiaries(AuthenticatedUser actor, String q, UUID projectId, String type,
            String status, UUID zoneId, Pageable pageable) {
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        if (q != null && !q.isBlank() && !canReadBeneficiaryNominative(actor)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "La recherche nominative requiert un droit dedie.");
        }
        Specification<Beneficiary> spec = beneficiarySpec(actor, q, projectId, type, status, zoneId);
        Page<BeneficiaryView> page = beneficiaryRepository.findAll(spec, pageable)
                .map(b -> toBeneficiaryView(actor, b));
        if (canReadBeneficiaryNominative(actor)) {
            audit(actor, "BENEFICIARY_LIST_NOMINATIVE", "Beneficiary", null, null, null);
        }
        return page;
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryView> searchBeneficiaries(AuthenticatedUser actor, String q, UUID projectId, String type,
            String status, UUID zoneId) {
        if (q == null || q.isBlank()) {
            throw new ValidationException("q", "requis pour la recherche");
        }
        if (!canReadBeneficiaryNominative(actor)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "La recherche nominative requiert un droit dedie.");
        }
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        return beneficiaryRepository.findAll(beneficiarySpec(actor, q, projectId, type, status, zoneId),
                Sort.by(Sort.Direction.ASC, "fullName")).stream()
                .limit(50)
                .map(b -> toBeneficiaryView(actor, b))
                .toList();
    }

    @Transactional(readOnly = true)
    public BeneficiaryView getBeneficiary(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Beneficiary beneficiary = requireBeneficiary(actor, id);
        boolean nominative = canReadBeneficiaryNominative(actor);
        boolean sensitive = canReadBeneficiarySensitive(actor);
        audit(actor, nominative ? "BENEFICIARY_READ_NOMINATIVE" : "BENEFICIARY_READ", "Beneficiary",
                beneficiary.getId().toString(), ip, ua);
        if (sensitive) {
            audit(actor, "BENEFICIARY_READ_SENSITIVE", "Beneficiary", beneficiary.getId().toString(), ip, ua);
        }
        return toBeneficiaryView(actor, beneficiary);
    }

    @Transactional
    public BeneficiaryView updateBeneficiary(AuthenticatedUser actor, UUID id, UpdateBeneficiaryRequest req,
            String ip, String ua) {
        Beneficiary beneficiary = requireBeneficiary(actor, id);
        if (beneficiary.getStatus() == BeneficiaryStatus.MERGED) {
            throw new ApiException(ErrorCode.CONFLICT, "Beneficiaire fusionne non modifiable.");
        }
        validateIdentity(req.birthDate(), req.ageYears());
        List<String> changed = new ArrayList<>();
        if (req.fullName() != null && !req.fullName().isBlank()
                && !req.fullName().trim().equals(beneficiary.getFullName())) {
            beneficiary.setFullName(req.fullName().trim());
            changed.add("fullName");
        }
        applyBeneficiary(beneficiary, actor, req.birthDate(), req.ageYears(), req.gender(), req.phone(),
                req.nationalIdRef(), req.villageId(), req.vulnerabilityCategory(), req.vulnerabilityNotes(), false);
        beneficiaryRepository.save(beneficiary);
        recordHistory(beneficiary.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                beneficiary.getId(), "UPDATED", Map.of("fields", changed));
        audit(actor, "BENEFICIARY_UPDATED", "Beneficiary", beneficiary.getId().toString(), ip, ua);
        return toBeneficiaryView(actor, beneficiary);
    }

    @Transactional
    public BeneficiaryView updateBeneficiaryStatus(AuthenticatedUser actor, UUID id, StatusUpdateRequest req,
            String ip, String ua) {
        Beneficiary beneficiary = requireBeneficiary(actor, id);
        BeneficiaryStatus target = parseBeneficiaryStatus(req.status());
        if (target == BeneficiaryStatus.MERGED) {
            throw new ValidationException("status", "MERGED est reserve a la fusion controlee");
        }
        BeneficiaryStatus previous = beneficiary.getStatus();
        if (previous == BeneficiaryStatus.MERGED) {
            throw new ApiException(ErrorCode.CONFLICT, "Beneficiaire fusionne non modifiable.");
        }
        beneficiary.setStatus(target);
        beneficiaryRepository.save(beneficiary);
        recordHistory(beneficiary.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                beneficiary.getId(), "STATUS_CHANGED",
                Map.of("from", previous.name(), "to", target.name(), "reason", nullSafe(req.reason())));
        audit(actor, "BENEFICIARY_STATUS_CHANGED", "Beneficiary", beneficiary.getId().toString(), ip, ua);
        return toBeneficiaryView(actor, beneficiary);
    }

    @Transactional(readOnly = true)
    public BeneficiaryTimelineView beneficiaryTimeline(AuthenticatedUser actor, UUID id) {
        Beneficiary beneficiary = requireBeneficiary(actor, id);
        List<BeneficiaryHistoryView> events = historyRepository
                .findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByOccurredAtDesc(
                        beneficiary.getOrganization().getId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                        beneficiary.getId())
                .stream().map(this::toHistoryView).toList();
        List<BeneficiaryProjectView> enrollments = beneficiaryProjectRepository
                .findByBeneficiaryIdOrderByRegisteredAtDesc(beneficiary.getId())
                .stream().map(this::toEnrollmentView).toList();
        List<InterventionView> interventions = interventionRepository
                .findByBeneficiaryIdOrderByOccurredAtDesc(beneficiary.getId())
                .stream().map(i -> toInterventionView(actor, i)).toList();
        List<HouseholdMemberView> memberships = memberRepository.findByBeneficiaryId(beneficiary.getId())
                .stream().map(m -> toMemberView(actor, m)).toList();
        boolean nominative = canReadBeneficiaryNominative(actor);
        return new BeneficiaryTimelineView(beneficiary.getId(),
                nominative ? beneficiary.getFullName() : MASKED_NAME, beneficiary.getStatus().name(),
                beneficiary.getMergedInto() == null ? null : beneficiary.getMergedInto().getId(),
                events, enrollments, interventions, memberships);
    }

    // ---------------------------------------------------------------------
    // Menages
    // ---------------------------------------------------------------------

    @Transactional
    public HouseholdView createHousehold(AuthenticatedUser actor, CreateHouseholdRequest req, String ip, String ua) {
        User user = currentUser(actor);
        Household household = new Household(user.getOrganization());
        household.setHouseholdCode(trimToNull(req.householdCode()));
        household.setHeadName(trimToNull(req.headName()));
        household.setNotes(trimToNull(req.notes()));
        if (req.headBeneficiaryId() != null) {
            Beneficiary head = requireBeneficiary(actor, req.headBeneficiaryId());
            household.setHeadBeneficiary(head);
            if (household.getHeadName() == null) {
                household.setHeadName(head.getFullName());
            }
        }
        if (req.villageId() != null) {
            household.setVillage(villageRepository.findById(req.villageId())
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        }
        householdRepository.save(household);
        recordHistory(household.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                household.getId(), "CREATED", Map.of("status", household.getStatus().name()));
        audit(actor, "HOUSEHOLD_CREATED", "Household", household.getId().toString(), ip, ua);
        return toHouseholdView(actor, household);
    }

    @Transactional(readOnly = true)
    public Page<HouseholdView> listHouseholds(AuthenticatedUser actor, String q, UUID projectId, String status,
            UUID zoneId, Pageable pageable) {
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        if (q != null && !q.isBlank() && !canReadHouseholdNominative(actor)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "La recherche nominative requiert un droit dedie.");
        }
        return householdRepository.findAll(householdSpec(actor, q, projectId, status, zoneId), pageable)
                .map(h -> toHouseholdView(actor, h));
    }

    @Transactional(readOnly = true)
    public HouseholdView getHousehold(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Household household = requireHousehold(actor, id);
        boolean nominative = canReadHouseholdNominative(actor);
        audit(actor, nominative ? "HOUSEHOLD_READ_NOMINATIVE" : "HOUSEHOLD_READ", "Household",
                household.getId().toString(), ip, ua);
        return toHouseholdView(actor, household);
    }

    @Transactional
    public HouseholdView updateHousehold(AuthenticatedUser actor, UUID id, CreateHouseholdRequest req, String ip,
            String ua) {
        Household household = requireHousehold(actor, id);
        if (household.getStatus() == HouseholdStatus.DISSOLVED) {
            throw new ApiException(ErrorCode.CONFLICT, "Menage dissous non modifiable.");
        }
        if (req.householdCode() != null) {
            household.setHouseholdCode(trimToNull(req.householdCode()));
        }
        if (req.headName() != null) {
            household.setHeadName(trimToNull(req.headName()));
        }
        if (req.notes() != null) {
            household.setNotes(trimToNull(req.notes()));
        }
        if (req.headBeneficiaryId() != null) {
            Beneficiary head = requireBeneficiary(actor, req.headBeneficiaryId());
            household.setHeadBeneficiary(head);
            household.setHeadName(head.getFullName());
        }
        if (req.villageId() != null) {
            household.setVillage(villageRepository.findById(req.villageId())
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        }
        householdRepository.save(household);
        recordHistory(household.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                household.getId(), "UPDATED", Map.of());
        audit(actor, "HOUSEHOLD_UPDATED", "Household", household.getId().toString(), ip, ua);
        return toHouseholdView(actor, household);
    }

    @Transactional
    public HouseholdView updateHouseholdStatus(AuthenticatedUser actor, UUID id, StatusUpdateRequest req, String ip,
            String ua) {
        Household household = requireHousehold(actor, id);
        HouseholdStatus target = parseHouseholdStatus(req.status());
        HouseholdStatus previous = household.getStatus();
        household.setStatus(target);
        householdRepository.save(household);
        recordHistory(household.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                household.getId(), "STATUS_CHANGED",
                Map.of("from", previous.name(), "to", target.name(), "reason", nullSafe(req.reason())));
        audit(actor, "HOUSEHOLD_STATUS_CHANGED", "Household", household.getId().toString(), ip, ua);
        return toHouseholdView(actor, household);
    }

    @Transactional
    public HouseholdMemberView addMember(AuthenticatedUser actor, UUID householdId, HouseholdMemberRequest req,
            String ip, String ua) {
        Household household = requireHousehold(actor, householdId);
        if (household.getStatus() == HouseholdStatus.DISSOLVED) {
            throw new ApiException(ErrorCode.CONFLICT, "Menage dissous.");
        }
        Beneficiary beneficiary = requireBeneficiary(actor, req.beneficiaryId());
        if (beneficiary.getStatus() != BeneficiaryStatus.ACTIVE) {
            throw new ValidationException("beneficiaryId", "beneficiaire non actif");
        }
        String relationship = normalizeRelationship(req.relationship());
        if (memberRepository.findFirstByHouseholdIdAndBeneficiaryIdAndActiveTrue(householdId, beneficiary.getId())
                .isPresent()) {
            throw new ApiException(ErrorCode.CONFLICT, "Membre deja rattache au menage.");
        }
        if ("HEAD".equals(relationship)) {
            memberRepository.findFirstByHouseholdIdAndRelationshipAndActiveTrue(householdId, "HEAD")
                    .filter(existing -> !existing.getBeneficiary().getId().equals(beneficiary.getId()))
                    .ifPresent(existing -> {
                        throw new ApiException(ErrorCode.CONFLICT, "Un chef de menage actif existe deja.");
                    });
            household.setHeadBeneficiary(beneficiary);
            household.setHeadName(beneficiary.getFullName());
            householdRepository.save(household);
        }
        HouseholdMember member = new HouseholdMember(household, beneficiary);
        member.setRelationship(relationship);
        member.setStartDate(req.startDate() == null ? LocalDate.now() : req.startDate());
        memberRepository.save(member);
        recordHistory(household.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                household.getId(), "MEMBER_ADDED",
                Map.of("memberId", member.getId(), "beneficiaryId", beneficiary.getId(), "relationship", relationship));
        audit(actor, "HOUSEHOLD_MEMBER_ADDED", "HouseholdMember", member.getId().toString(), ip, ua);
        return toMemberView(actor, member);
    }

    @Transactional
    public void closeMember(AuthenticatedUser actor, UUID householdId, UUID memberId, String ip, String ua) {
        Household household = requireHousehold(actor, householdId);
        HouseholdMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!member.getHousehold().getId().equals(householdId)) {
            throw new NotFoundException(NOT_FOUND);
        }
        if (!member.isActive()) {
            return;
        }
        member.setActive(false);
        member.setEndDate(LocalDate.now());
        memberRepository.save(member);
        if ("HEAD".equals(member.getRelationship())
                && household.getHeadBeneficiary() != null
                && household.getHeadBeneficiary().getId().equals(member.getBeneficiary().getId())) {
            household.setHeadBeneficiary(null);
            householdRepository.save(household);
        }
        recordHistory(household.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                household.getId(), "MEMBER_CLOSED",
                Map.of("memberId", member.getId(), "beneficiaryId", member.getBeneficiary().getId()));
        audit(actor, "HOUSEHOLD_MEMBER_CLOSED", "HouseholdMember", member.getId().toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public HouseholdTimelineView householdTimeline(AuthenticatedUser actor, UUID householdId) {
        Household household = requireHousehold(actor, householdId);
        List<HouseholdMemberView> members = memberRepository.findByHouseholdId(householdId).stream()
                .map(m -> toMemberView(actor, m)).toList();
        List<BeneficiaryHistoryView> events = historyRepository
                .findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByOccurredAtDesc(
                        household.getOrganization().getId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                        household.getId())
                .stream().map(this::toHistoryView).toList();
        return new HouseholdTimelineView(household.getId(), household.getHouseholdCode(),
                household.getStatus().name(), memberRepository.countByHouseholdIdAndActiveTrue(householdId),
                members, events);
    }

    @Transactional
    public SplitHouseholdResult splitHousehold(AuthenticatedUser actor, UUID householdId, SplitHouseholdRequest req,
            String ip, String ua) {
        Household source = requireHousehold(actor, householdId);
        if (source.getStatus() == HouseholdStatus.DISSOLVED) {
            throw new ApiException(ErrorCode.CONFLICT, "Menage dissous.");
        }
        User user = currentUser(actor);
        Household target = new Household(source.getOrganization() == null ? user.getOrganization()
                : source.getOrganization());
        target.setHouseholdCode(trimToNull(req.newHouseholdCode()));
        target.setHeadName(trimToNull(req.newHeadName()));
        if (req.newVillageId() != null) {
            target.setVillage(villageRepository.findById(req.newVillageId())
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        } else {
            target.setVillage(source.getVillage());
        }
        householdRepository.save(target);
        List<HouseholdMemberView> moved = new ArrayList<>();
        for (UUID memberId : req.memberIds()) {
            HouseholdMember member = memberRepository.findById(memberId)
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND));
            if (!member.getHousehold().getId().equals(source.getId()) || !member.isActive()) {
                throw new ValidationException("memberIds", "membre hors menage source ou inactif");
            }
            closeMemberInternal(member, LocalDate.now());
            HouseholdMember newMember = new HouseholdMember(target, member.getBeneficiary());
            newMember.setRelationship(member.getRelationship());
            newMember.setStartDate(LocalDate.now());
            memberRepository.save(newMember);
            if ("HEAD".equals(member.getRelationship())) {
                target.setHeadBeneficiary(member.getBeneficiary());
                target.setHeadName(member.getBeneficiary().getFullName());
                householdRepository.save(target);
            }
            HouseholdLineage lineage = new HouseholdLineage(source, target, "SPLIT");
            lineage.setMemberId(newMember.getId());
            lineage.setBeneficiaryId(member.getBeneficiary().getId());
            lineage.setReason(req.reason());
            lineage.setCreatedBy(actor.userId());
            lineageRepository.save(lineage);
            recordHistory(source.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                    source.getId(), "MEMBER_SPLIT",
                    Map.of("memberId", newMember.getId(), "targetHouseholdId", target.getId()));
            moved.add(toMemberView(actor, newMember));
        }
        audit(actor, "HOUSEHOLD_SPLIT", "Household", source.getId().toString(), ip, ua);
        return new SplitHouseholdResult(toHouseholdView(actor, source), toHouseholdView(actor, target), moved);
    }

    @Transactional
    public HouseholdMemberView transferMember(AuthenticatedUser actor, UUID householdId, TransferMemberRequest req,
            String ip, String ua) {
        Household source = requireHousehold(actor, householdId);
        Household target = requireHousehold(actor, req.targetHouseholdId());
        if (target.getStatus() == HouseholdStatus.DISSOLVED) {
            throw new ApiException(ErrorCode.CONFLICT, "Menage cible dissous.");
        }
        HouseholdMember member = memberRepository.findById(req.memberId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!member.getHousehold().getId().equals(source.getId()) || !member.isActive()) {
            throw new NotFoundException(NOT_FOUND);
        }
        String relationship = req.relationship() == null || req.relationship().isBlank()
                ? member.getRelationship()
                : normalizeRelationship(req.relationship());
        closeMemberInternal(member, LocalDate.now());
        HouseholdMember newMember = new HouseholdMember(target, member.getBeneficiary());
        newMember.setRelationship(relationship);
        newMember.setStartDate(LocalDate.now());
        memberRepository.save(newMember);
        if ("HEAD".equals(relationship)) {
            target.setHeadBeneficiary(member.getBeneficiary());
            target.setHeadName(member.getBeneficiary().getFullName());
            householdRepository.save(target);
        }
        HouseholdLineage lineage = new HouseholdLineage(source, target, "TRANSFER");
        lineage.setMemberId(newMember.getId());
        lineage.setBeneficiaryId(member.getBeneficiary().getId());
        lineage.setReason(req.reason());
        lineage.setCreatedBy(actor.userId());
        lineageRepository.save(lineage);
        recordHistory(target.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                target.getId(), "MEMBER_TRANSFERRED",
                Map.of("memberId", newMember.getId(), "sourceHouseholdId", source.getId()));
        audit(actor, "HOUSEHOLD_MEMBER_TRANSFERRED", "HouseholdMember", newMember.getId().toString(), ip, ua);
        return toMemberView(actor, newMember);
    }

    @Transactional(readOnly = true)
    public List<HouseholdLineageView> householdLineage(AuthenticatedUser actor, UUID householdId) {
        requireHousehold(actor, householdId);
        return lineageRepository.findBySourceHouseholdIdOrTargetHouseholdIdOrderByCreatedAtDesc(householdId, householdId)
                .stream().map(this::toLineageView).toList();
    }

    @Transactional(readOnly = true)
    public List<HouseholdMemberView> householdMembers(AuthenticatedUser actor, UUID householdId) {
        requireHousehold(actor, householdId);
        return memberRepository.findByHouseholdId(householdId).stream()
                .map(m -> toMemberView(actor, m)).toList();
    }

    // ---------------------------------------------------------------------
    // Inscriptions projet
    // ---------------------------------------------------------------------

    @Transactional
    public BeneficiaryProjectView enrollBeneficiaryProject(AuthenticatedUser actor, UUID beneficiaryId,
            BeneficiaryProjectRequest req, String ip, String ua) {
        Beneficiary beneficiary = requireBeneficiary(actor, beneficiaryId);
        if (beneficiary.getStatus() != BeneficiaryStatus.ACTIVE) {
            throw new ValidationException("beneficiaryId", "beneficiaire non actif");
        }
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireProjectOrganization(actor, project);
        DirectIndirect directIndirect = parseDirectIndirect(req.directIndirect());
        BeneficiaryProject enrollment = beneficiaryProjectRepository
                .findByBeneficiaryIdAndProjectId(beneficiaryId, req.projectId())
                .orElseGet(() -> new BeneficiaryProject(beneficiary, project, directIndirect));
        enrollment.setDirectIndirect(directIndirect);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setExitDate(null);
        enrollment.setBeneficiaryType(parseBeneficiaryTypeOrNull(req.beneficiaryType()));
        enrollment.setCategory(trimToNull(req.category()));
        enrollment.setNotes(trimToNull(req.notes()));
        enrollment.setZone(resolveZone(project, req.zoneId()));
        if (req.registrationDate() != null) {
            enrollment.setRegisteredAt(req.registrationDate().atStartOfDay().toInstant(ZoneOffset.UTC));
        }
        enrollment.setCreatedBy(currentUser(actor));
        beneficiaryProjectRepository.save(enrollment);
        recordHistory(beneficiary.getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.BENEFICIARY_PROJECT, enrollment.getId(), "ENROLLED",
                Map.of("beneficiaryId", beneficiaryId, "projectId", project.getId(),
                        "directIndirect", directIndirect.name()));
        recordHistory(beneficiary.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                beneficiaryId, "PROJECT_ENROLLED", Map.of("projectId", project.getId()));
        audit(actor, "BENEFICIARY_PROJECT_ENROLLED", "BeneficiaryProject", enrollment.getId().toString(), ip, ua);
        return toEnrollmentView(enrollment);
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryProjectView> listBeneficiaryProjects(AuthenticatedUser actor, UUID beneficiaryId) {
        requireBeneficiary(actor, beneficiaryId);
        return beneficiaryProjectRepository.findByBeneficiaryIdOrderByRegisteredAtDesc(beneficiaryId).stream()
                .map(this::toEnrollmentView).toList();
    }

    @Transactional
    public BeneficiaryProjectView updateEnrollment(AuthenticatedUser actor, UUID beneficiaryId, UUID enrollmentId,
            UpdateBeneficiaryProjectRequest req, String ip, String ua) {
        Beneficiary beneficiary = requireBeneficiary(actor, beneficiaryId);
        BeneficiaryProject enrollment = beneficiaryProjectRepository
                .findByIdAndBeneficiaryId(enrollmentId, beneficiaryId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (req.directIndirect() != null && !req.directIndirect().isBlank()) {
            enrollment.setDirectIndirect(parseDirectIndirect(req.directIndirect()));
        }
        if (req.beneficiaryType() != null) {
            enrollment.setBeneficiaryType(parseBeneficiaryTypeOrNull(req.beneficiaryType()));
        }
        if (req.category() != null) {
            enrollment.setCategory(trimToNull(req.category()));
        }
        if (req.zoneId() != null) {
            enrollment.setZone(resolveZone(enrollment.getProject(), req.zoneId()));
        }
        if (req.notes() != null) {
            enrollment.setNotes(trimToNull(req.notes()));
        }
        if (req.status() != null && !req.status().isBlank()) {
            EnrollmentStatus target = parseEnrollmentStatus(req.status());
            if (target == EnrollmentStatus.MERGED) {
                throw new ValidationException("status", "MERGED est reserve a la fusion controlee");
            }
            enrollment.setStatus(target);
            if (target == EnrollmentStatus.EXITED) {
                enrollment.setExitDate(req.exitDate() == null ? LocalDate.now() : req.exitDate());
            } else {
                enrollment.setExitDate(null);
            }
        } else if (req.exitDate() != null) {
            enrollment.setExitDate(req.exitDate());
        }
        if (enrollment.getExitDate() != null) {
            period.requireObserved(enrollment.getProject().getId(), enrollment.getExitDate(), "exitDate",
                    "La sortie du projet");
        }
        beneficiaryProjectRepository.save(enrollment);
        recordHistory(beneficiary.getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.BENEFICIARY_PROJECT, enrollment.getId(), "UPDATED",
                Map.of("status", enrollment.getStatus().name()));
        recordHistory(beneficiary.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                beneficiaryId, "PROJECT_UPDATED", Map.of("projectId", enrollment.getProject().getId()));
        audit(actor, "BENEFICIARY_PROJECT_UPDATED", "BeneficiaryProject", enrollment.getId().toString(), ip, ua);
        return toEnrollmentView(enrollment);
    }

    @Transactional
    public void exitEnrollment(AuthenticatedUser actor, UUID beneficiaryId, UUID enrollmentId, String ip,
            String ua) {
        Beneficiary beneficiary = requireBeneficiary(actor, beneficiaryId);
        BeneficiaryProject enrollment = beneficiaryProjectRepository
                .findByIdAndBeneficiaryId(enrollmentId, beneficiaryId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        enrollment.setStatus(EnrollmentStatus.EXITED);
        enrollment.setExitDate(LocalDate.now());
        beneficiaryProjectRepository.save(enrollment);
        recordHistory(beneficiary.getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.BENEFICIARY_PROJECT, enrollment.getId(), "EXITED", Map.of());
        recordHistory(beneficiary.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                beneficiaryId, "PROJECT_EXITED", Map.of("projectId", enrollment.getProject().getId()));
        audit(actor, "BENEFICIARY_PROJECT_EXITED", "BeneficiaryProject", enrollment.getId().toString(), ip, ua);
    }

    // ---------------------------------------------------------------------
    // Interventions
    // ---------------------------------------------------------------------

    @Transactional
    public InterventionView createIntervention(AuthenticatedUser actor, CreateInterventionRequest req, String ip,
            String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        ProjectRef project = projectRepository.findById(req.projectId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireProjectOrganization(actor, project);
        if (req.beneficiaryId() == null && req.householdId() == null) {
            throw new ValidationException("beneficiaryId", "beneficiaire ou menage requis");
        }
        period.requireObserved(project.getId(), req.occurredAt(), "occurredAt", "L'intervention");
        Intervention intervention = new Intervention(project, req.type().trim(),
                parseDirectIndirect(req.directIndirect()), req.occurredAt());
        if (req.beneficiaryId() != null) {
            Beneficiary beneficiary = requireBeneficiary(actor, req.beneficiaryId());
            if (beneficiary.getStatus() != BeneficiaryStatus.ACTIVE) {
                throw new ValidationException("beneficiaryId", "beneficiaire non actif");
            }
            intervention.setBeneficiary(beneficiary);
        }
        if (req.householdId() != null) {
            Household household = requireHousehold(actor, req.householdId());
            if (household.getStatus() == HouseholdStatus.DISSOLVED) {
                throw new ValidationException("householdId", "menage dissous");
            }
            intervention.setHousehold(household);
        }
        if (req.activityId() != null) {
            ProjectActivity activity = activityRepository.findByIdAndProjectId(req.activityId(), project.getId())
                    .orElseThrow(() -> new ValidationException("activityId", "activite hors projet"));
            intervention.setActivity(activity);
        }
        intervention.setZone(resolveZone(project, req.zoneId()));
        intervention.setQuantity(req.quantity());
        intervention.setUnit(trimToNull(req.unit()));
        evidenceGuard.requireUsable(req.evidenceDocumentIds(), project);
        intervention.setEvidenceDocumentIds(toJson(
                req.evidenceDocumentIds() == null ? List.of() : req.evidenceDocumentIds()));
        User user = currentUser(actor);
        intervention.setCreatedBy(user);
        intervention.setResponsible(req.responsibleUserId() == null ? user
                : userRepository.findById(req.responsibleUserId())
                        .filter(candidate -> sameOrganization(candidate, user.getOrganization()))
                        .orElseThrow(() -> new ValidationException("responsibleUserId", "utilisateur hors organisation")));
        interventionRepository.save(intervention);
        recordHistory(project.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.INTERVENTION,
                intervention.getId(), "CREATED", Map.of("status", intervention.getStatus().name(),
                        "projectId", project.getId()));
        if (intervention.getBeneficiary() != null) {
            recordHistory(project.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                    intervention.getBeneficiary().getId(), "INTERVENTION_CREATED",
                    Map.of("interventionId", intervention.getId(), "projectId", project.getId()));
        }
        if (intervention.getHousehold() != null) {
            recordHistory(project.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.HOUSEHOLD,
                    intervention.getHousehold().getId(), "INTERVENTION_CREATED",
                    Map.of("interventionId", intervention.getId(), "projectId", project.getId()));
        }
        audit(actor, "INTERVENTION_CREATED", "Intervention", intervention.getId().toString(), ip, ua);
        return toInterventionView(actor, intervention);
    }

    @Transactional(readOnly = true)
    public Page<InterventionView> listInterventions(AuthenticatedUser actor, UUID beneficiaryId, UUID householdId,
            UUID projectId, String type, String status, LocalDate from, LocalDate to, Pageable pageable) {
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        User user = currentUser(actor);
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        Specification<Intervention> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("project").get("organization").get("id"),
                    user.getOrganization().getId()));
            if (beneficiaryId != null) {
                predicates.add(cb.equal(root.get("beneficiary").get("id"), beneficiaryId));
            }
            if (householdId != null) {
                predicates.add(cb.equal(root.get("household").get("id"), householdId));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            } else if (restriction.isPresent()) {
                predicates.add(root.get("project").get("id").in(restriction.get()));
            }
            if (type != null && !type.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("type")), type.toLowerCase(Locale.ROOT).trim()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseInterventionStatus(status)));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return interventionRepository.findAll(spec, pageable).map(i -> toInterventionView(actor, i));
    }

    @Transactional(readOnly = true)
    public InterventionView getIntervention(AuthenticatedUser actor, UUID id) {
        Intervention intervention = requireIntervention(actor, id);
        return toInterventionView(actor, intervention);
    }

    @Transactional
    public InterventionView updateIntervention(AuthenticatedUser actor, UUID id, UpdateInterventionRequest req,
            String ip, String ua) {
        Intervention intervention = requireIntervention(actor, id);
        if (intervention.getStatus() != InterventionStatus.DRAFT
                && intervention.getStatus() != InterventionStatus.REJECTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Intervention non modifiable dans ce statut.");
        }
        if (req.type() != null && !req.type().isBlank()) {
            intervention.setType(req.type().trim());
        }
        if (req.directIndirect() != null && !req.directIndirect().isBlank()) {
            intervention.setDirectIndirect(parseDirectIndirect(req.directIndirect()));
        }
        if (req.occurredAt() != null) {
            period.requireObserved(intervention.getProject().getId(), req.occurredAt(), "occurredAt",
                    "L'intervention");
            intervention.setOccurredAt(req.occurredAt());
        }
        if (req.zoneId() != null) {
            intervention.setZone(resolveZone(intervention.getProject(), req.zoneId()));
        }
        if (req.quantity() != null) {
            intervention.setQuantity(req.quantity());
        }
        if (req.unit() != null) {
            intervention.setUnit(trimToNull(req.unit()));
        }
        if (req.evidenceDocumentIds() != null) {
            evidenceGuard.requireUsable(req.evidenceDocumentIds(), intervention.getProject());
            intervention.setEvidenceDocumentIds(toJson(
                req.evidenceDocumentIds() == null ? List.of() : req.evidenceDocumentIds()));
        }
        if (req.responsibleUserId() != null) {
            User user = currentUser(actor);
            intervention.setResponsible(userRepository.findById(req.responsibleUserId())
                    .filter(candidate -> sameOrganization(candidate, user.getOrganization()))
                    .orElseThrow(() -> new ValidationException("responsibleUserId", "utilisateur hors organisation")));
        }
        interventionRepository.save(intervention);
        recordHistory(intervention.getProject().getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.INTERVENTION, intervention.getId(), "UPDATED",
                Map.of("status", intervention.getStatus().name()));
        audit(actor, "INTERVENTION_UPDATED", "Intervention", intervention.getId().toString(), ip, ua);
        return toInterventionView(actor, intervention);
    }

    @Transactional
    public InterventionView submitIntervention(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Intervention intervention = requireIntervention(actor, id);
        if (intervention.getStatus() != InterventionStatus.DRAFT
                && intervention.getStatus() != InterventionStatus.REJECTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une intervention brouillon ou rejetee peut etre soumise.");
        }
        InterventionStatus previous = intervention.getStatus();
        intervention.setStatus(InterventionStatus.SUBMITTED);
        intervention.setSubmittedAt(Instant.now());
        intervention.setRejectionReason(null);
        interventionRepository.save(intervention);
        recordHistory(intervention.getProject().getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.INTERVENTION, intervention.getId(), "SUBMITTED",
                Map.of("from", previous.name(), "to", intervention.getStatus().name()));
        audit(actor, "INTERVENTION_SUBMITTED", "Intervention", intervention.getId().toString(), ip, ua);
        return toInterventionView(actor, intervention);
    }

    @Transactional
    public InterventionView validateIntervention(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Intervention intervention = requireIntervention(actor, id);
        if (intervention.getStatus() != InterventionStatus.SUBMITTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une intervention soumise peut etre validee.");
        }
        requireOtherDecider(actor, intervention);
        intervention.setStatus(InterventionStatus.VALIDATED);
        intervention.setValidatedAt(Instant.now());
        intervention.setValidatedBy(currentUser(actor));
        intervention.setRejectionReason(null);
        interventionRepository.save(intervention);
        recordHistory(intervention.getProject().getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.INTERVENTION, intervention.getId(), "VALIDATED",
                Map.of("from", InterventionStatus.SUBMITTED.name(), "to", intervention.getStatus().name()));
        audit(actor, "INTERVENTION_VALIDATED", "Intervention", intervention.getId().toString(), ip, ua);
        return toInterventionView(actor, intervention);
    }

    @Transactional
    public InterventionView rejectIntervention(AuthenticatedUser actor, UUID id, RejectInterventionRequest req,
            String ip, String ua) {
        Intervention intervention = requireIntervention(actor, id);
        if (intervention.getStatus() != InterventionStatus.SUBMITTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Seule une intervention soumise peut etre rejetee.");
        }
        requireOtherDecider(actor, intervention);
        intervention.setStatus(InterventionStatus.REJECTED);
        intervention.setRejectionReason(req.reason().trim());
        interventionRepository.save(intervention);
        recordHistory(intervention.getProject().getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.INTERVENTION, intervention.getId(), "REJECTED",
                Map.of("from", InterventionStatus.SUBMITTED.name(), "to", intervention.getStatus().name(),
                        "reason", req.reason().trim()));
        audit(actor, "INTERVENTION_REJECTED", "Intervention", intervention.getId().toString(), ip, ua);
        return toInterventionView(actor, intervention);
    }

    /** Separation des taches (B40) : l'auteur d'une intervention ne la valide ni ne la rejette. */
    private static void requireOtherDecider(AuthenticatedUser actor, Intervention intervention) {
        User author = intervention.getCreatedBy();
        if (author != null && author.getId().equals(actor.userId())) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "L'auteur d'une intervention ne peut pas la valider ni la rejeter.");
        }
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryHistoryView> interventionHistory(AuthenticatedUser actor, UUID id) {
        Intervention intervention = requireIntervention(actor, id);
        return historyRepository.findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByOccurredAtDesc(
                intervention.getProject().getOrganization().getId(), BeneficiaryHistorySubjectType.INTERVENTION,
                intervention.getId()).stream().map(this::toHistoryView).toList();
    }

    // ---------------------------------------------------------------------
    // Doublons et fusion
    // ---------------------------------------------------------------------

    @Transactional
    public List<DuplicateCandidateView> duplicateCheck(AuthenticatedUser actor, DuplicateCheckRequest req, String ip,
            String ua) {
        if (req == null || req.candidate() == null) {
            throw new ValidationException("candidate", "requis");
        }
        User user = currentUser(actor);
        Beneficiary reference = req.beneficiaryId() == null ? null : requireBeneficiary(actor, req.beneficiaryId());
        DuplicateCheckRequest.Candidate candidate = req.candidate();
        String name = trimToNull(candidate.fullName());
        if (name == null && reference != null) {
            name = reference.getFullName();
        }
        if (name == null) {
            throw new ValidationException("candidate.fullName", "requis");
        }
        LocalDate birthDate = candidate.birthDate() != null ? candidate.birthDate()
                : reference == null ? null : reference.getBirthDate();
        Integer ageYears = candidate.ageYears() != null ? candidate.ageYears()
                : reference == null ? null : reference.getAgeYears();
        String phone = candidate.phone() != null ? candidate.phone()
                : reference == null ? null : reference.getPhone();
        String nationalIdRef = candidate.nationalIdRef() != null ? candidate.nationalIdRef()
                : reference == null ? null : reference.getNationalIdRef();
        UUID villageId = candidate.villageId() != null ? candidate.villageId()
                : reference == null || reference.getVillage() == null ? null : reference.getVillage().getId();
        String gender = candidate.gender() != null ? candidate.gender()
                : reference == null ? null : reference.getGender();
        String query = name.toLowerCase(Locale.ROOT).trim();
        List<Beneficiary> pool = beneficiaryRepository.findAll((root, criteriaQuery, cb) -> cb.and(
                cb.equal(root.get("organization").get("id"), user.getOrganization().getId()),
                cb.notEqual(root.get("status"), BeneficiaryStatus.MERGED),
                cb.like(cb.lower(root.get("fullName")), "%" + query + "%")));
        List<DuplicateCandidateView> results = new ArrayList<>();
        for (Beneficiary existing : pool) {
            if (reference != null && existing.getId().equals(reference.getId())) {
                continue;
            }
            if (!isBeneficiaryAccessible(actor, existing)) {
                continue;
            }
            Score score = scoreCandidate(existing, name, birthDate, ageYears, gender, phone, nationalIdRef, villageId);
            if (score.value() < MIN_DUPLICATE_SCORE) {
                continue;
            }
            DuplicateCase duplicateCase = null;
            if (reference != null && score.value() >= PERSIST_DUPLICATE_SCORE) {
                duplicateCase = upsertDuplicateCase(user.getOrganization(), actor, reference, existing, score);
            }
            results.add(toDuplicateCandidateView(actor, existing, score, duplicateCase));
        }
        results.sort(Comparator.comparing(DuplicateCandidateView::score).reversed());
        audit(actor, "BENEFICIARY_DUPLICATE_CHECK", "Beneficiary", reference == null ? null
                : reference.getId().toString(), ip, ua);
        return results.stream().limit(20).toList();
    }

    @Transactional
    public DuplicateCaseView signalDuplicate(AuthenticatedUser actor, DuplicateSignalRequest req, String ip,
            String ua) {
        if (req.beneficiaryId().equals(req.candidateBeneficiaryId())) {
            throw new ValidationException("candidateBeneficiaryId", "un beneficiaire ne peut etre son propre doublon");
        }
        Beneficiary beneficiary = requireBeneficiary(actor, req.beneficiaryId());
        Beneficiary candidate = requireBeneficiary(actor, req.candidateBeneficiaryId());
        User user = currentUser(actor);
        Score score = new Score(100, List.of("SIGNALEMENT_MANUEL"));
        DuplicateCase duplicateCase = upsertDuplicateCase(user.getOrganization(), actor, beneficiary, candidate, score);
        duplicateCase.setNote(trimToNull(req.note()));
        duplicateCaseRepository.save(duplicateCase);
        audit(actor, "BENEFICIARY_DUPLICATE_SIGNALED", "DuplicateCase",
                duplicateCase.getId().toString(), ip, ua);
        return toDuplicateCaseView(actor, duplicateCase);
    }

    @Transactional(readOnly = true)
    public Page<DuplicateCaseView> listDuplicates(AuthenticatedUser actor, String status, Pageable pageable) {
        User user = currentUser(actor);
        DuplicateCaseStatus target = status == null || status.isBlank()
                ? DuplicateCaseStatus.OPEN
                : parseDuplicateCaseStatus(status);
        return duplicateCaseRepository.findByOrganizationIdAndStatus(user.getOrganization().getId(), target, pageable)
                .map(c -> toDuplicateCaseView(actor, c));
    }

    @Transactional(readOnly = true)
    public DuplicateCaseView getDuplicateCase(AuthenticatedUser actor, UUID id) {
        DuplicateCase duplicateCase = duplicateCaseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, duplicateCase.getOrganization().getId());
        return toDuplicateCaseView(actor, duplicateCase);
    }

    @Transactional
    public DuplicateCaseView resolveDuplicate(AuthenticatedUser actor, UUID caseId, ResolveDuplicateRequest req,
            String ip, String ua) {
        DuplicateCase duplicateCase = duplicateCaseRepository.findById(caseId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, duplicateCase.getOrganization().getId());
        if (duplicateCase.getStatus() != DuplicateCaseStatus.OPEN) {
            throw new ApiException(ErrorCode.CONFLICT, "Cas de doublon deja resolu.");
        }
        DuplicateResolution resolution = parseResolution(req.decision());
        User user = currentUser(actor);
        if (resolution == DuplicateResolution.MERGE) {
            requirePermission(actor, "beneficiary:merge");
            Beneficiary survivor = req.survivorId() == null ? duplicateCase.getBeneficiary()
                    : requireBeneficiary(actor, req.survivorId());
            if (!survivor.getId().equals(duplicateCase.getBeneficiary().getId())
                    && !survivor.getId().equals(duplicateCase.getCandidate().getId())) {
                throw new ValidationException("survivorId", "survivant hors du cas de doublon");
            }
            Beneficiary source = survivor.getId().equals(duplicateCase.getBeneficiary().getId())
                    ? duplicateCase.getCandidate()
                    : duplicateCase.getBeneficiary();
            mergeBeneficiaries(actor, source, survivor, req.note(), ip, ua);
            duplicateCase.setSurvivor(survivor);
            duplicateCase.setMergedBeneficiary(source);
        }
        duplicateCase.setStatus(DuplicateCaseStatus.RESOLVED);
        duplicateCase.setResolution(resolution);
        duplicateCase.setResolvedBy(user);
        duplicateCase.setResolvedAt(Instant.now());
        duplicateCase.setNote(trimToNull(req.note()));
        duplicateCaseRepository.save(duplicateCase);
        recordHistory(duplicateCase.getOrganization(), actor.userId(),
                BeneficiaryHistorySubjectType.DUPLICATE_CASE, duplicateCase.getId(), "RESOLVED",
                Map.of("resolution", resolution.name(),
                        "survivorId", duplicateCase.getSurvivor() == null ? "" : duplicateCase.getSurvivor().getId(),
                        "mergedBeneficiaryId", duplicateCase.getMergedBeneficiary() == null ? ""
                                : duplicateCase.getMergedBeneficiary().getId()));
        audit(actor, "BENEFICIARY_DUPLICATE_RESOLVED", "DuplicateCase", duplicateCase.getId().toString(), ip, ua);
        return toDuplicateCaseView(actor, duplicateCase);
    }

    @Transactional
    public BeneficiaryView mergeBeneficiaries(AuthenticatedUser actor, UUID sourceId, MergeBeneficiaryRequest req,
            String ip, String ua) {
        requirePermission(actor, "beneficiary:merge");
        if (sourceId.equals(req.survivorId())) {
            throw new ValidationException("survivorId", "le survivant doit etre distinct de la source");
        }
        Beneficiary source = requireBeneficiary(actor, sourceId);
        Beneficiary survivor = requireBeneficiary(actor, req.survivorId());
        mergeBeneficiaries(actor, source, survivor, req.reason(), ip, ua);
        return toBeneficiaryView(actor, survivor);
    }

    private void mergeBeneficiaries(AuthenticatedUser actor, Beneficiary source, Beneficiary survivor,
            String reason, String ip, String ua) {
        if (source.getStatus() == BeneficiaryStatus.MERGED) {
            throw new ApiException(ErrorCode.CONFLICT, "Beneficiaire source deja fusionne.");
        }
        if (survivor.getStatus() == BeneficiaryStatus.MERGED) {
            throw new ApiException(ErrorCode.CONFLICT, "Beneficiaire survivant deja fusionne.");
        }
        if (!source.getOrganization().getId().equals(survivor.getOrganization().getId())) {
            throw new ValidationException("survivorId", "organisations differentes");
        }
        for (BeneficiaryProject enrollment : beneficiaryProjectRepository.findByBeneficiaryId(source.getId())) {
            if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
                continue;
            }
            Optional<BeneficiaryProject> survivorEnrollment = beneficiaryProjectRepository
                    .findByBeneficiaryIdAndProjectId(survivor.getId(), enrollment.getProject().getId());
            if (survivorEnrollment.isPresent()) {
                enrollment.setStatus(EnrollmentStatus.MERGED);
                beneficiaryProjectRepository.save(enrollment);
                BeneficiaryProject existing = survivorEnrollment.get();
                if (existing.getStatus() != EnrollmentStatus.ACTIVE) {
                    existing.setStatus(EnrollmentStatus.ACTIVE);
                    existing.setExitDate(null);
                    beneficiaryProjectRepository.save(existing);
                }
            } else {
                enrollment.setBeneficiary(survivor);
                beneficiaryProjectRepository.save(enrollment);
            }
        }
        for (Intervention intervention : interventionRepository.findByBeneficiaryId(source.getId())) {
            intervention.setBeneficiary(survivor);
            interventionRepository.save(intervention);
        }
        for (HouseholdMember membership : memberRepository.findByBeneficiaryIdAndActiveTrue(source.getId())) {
            HouseholdMember existing = memberRepository.findFirstByHouseholdIdAndBeneficiaryIdAndActiveTrue(
                    membership.getHousehold().getId(), survivor.getId()).orElse(null);
            if (existing == null) {
                membership.setBeneficiary(survivor);
                memberRepository.save(membership);
            } else {
                membership.setActive(false);
                membership.setEndDate(LocalDate.now());
                memberRepository.save(membership);
            }
        }
        source.setStatus(BeneficiaryStatus.MERGED);
        source.setMergedInto(survivor);
        beneficiaryRepository.save(source);
        for (DuplicateCase openCase : duplicateCaseRepository.findOpenCasesInvolving(source.getId(),
                DuplicateCaseStatus.OPEN)) {
            openCase.setStatus(DuplicateCaseStatus.RESOLVED);
            openCase.setResolution(DuplicateResolution.MERGE);
            openCase.setSurvivor(survivor);
            openCase.setMergedBeneficiary(source);
            openCase.setResolvedBy(currentUser(actor));
            openCase.setResolvedAt(Instant.now());
            openCase.setNote(trimToNull(reason));
            duplicateCaseRepository.save(openCase);
            recordHistory(openCase.getOrganization(), actor.userId(),
                    BeneficiaryHistorySubjectType.DUPLICATE_CASE, openCase.getId(), "RESOLVED",
                    Map.of("resolution", DuplicateResolution.MERGE.name(),
                            "survivorId", survivor.getId(), "mergedBeneficiaryId", source.getId()));
        }
        recordHistory(source.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                source.getId(), "MERGED",
                Map.of("survivorId", survivor.getId(), "reason", nullSafe(reason)));
        recordHistory(survivor.getOrganization(), actor.userId(), BeneficiaryHistorySubjectType.BENEFICIARY,
                survivor.getId(), "MERGED_IN",
                Map.of("mergedBeneficiaryId", source.getId(), "reason", nullSafe(reason)));
        audit(actor, "BENEFICIARY_MERGED", "Beneficiary", source.getId().toString(), ip, ua);
    }

    // ---------------------------------------------------------------------
    // Comptages et exports
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public UniqueBeneficiaryStatsView uniqueBeneficiaryStats(AuthenticatedUser actor, UUID projectId,
            LocalDate fromDate, LocalDate toDate, UUID zoneId) {
        User user = currentUser(actor);
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        boolean restricted = restriction.isPresent();
        List<UUID> projectScope = new ArrayList<>();
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
            projectScope.add(projectId);
        } else if (restricted) {
            projectScope.addAll(restriction.get());
        }
        Set<UUID> direct = new HashSet<>();
        Set<UUID> indirect = new HashSet<>();
        Set<UUID> households = new HashSet<>();
        Set<UUID> memberIds = new HashSet<>();
        if (projectScope.isEmpty() && !restricted) {
            accumulateStats(user.getOrganization().getId(), null, fromDate, toDate, zoneId,
                    direct, indirect, households, memberIds);
        } else {
            for (UUID scopedProject : projectScope) {
                accumulateStats(user.getOrganization().getId(), scopedProject, fromDate, toDate, zoneId,
                        direct, indirect, households, memberIds);
            }
        }
        indirect.removeAll(direct);
        Set<UUID> unique = new LinkedHashSet<>(direct);
        unique.addAll(indirect);
        String scope = projectId != null ? "PROJECT" : restricted ? "PROJECT_RESTRICTION" : "ORGANIZATION";
        return new UniqueBeneficiaryStatsView(scope, projectId, fromDate, toDate, zoneId,
                direct.size(), indirect.size(), unique.size(), households.size(), memberIds.size(),
                unique.size(), COUNTING_RULES);
    }

    private void accumulateStats(UUID organizationId, UUID projectId, LocalDate fromDate, LocalDate toDate,
            UUID zoneId, Set<UUID> direct, Set<UUID> indirect, Set<UUID> households, Set<UUID> memberIds) {
        for (Object[] row : beneficiaryRepository.findIndividualContributions(organizationId, projectId,
                fromDate, toDate)) {
            UUID beneficiaryId = asUuid(row[0]);
            if (beneficiaryId == null || !matchesZone(asUuid(row[2]), asUuid(row[3]), zoneId)) {
                continue;
            }
            if (DirectIndirect.DIRECT.name().equals(String.valueOf(row[1]))) {
                direct.add(beneficiaryId);
            } else {
                indirect.add(beneficiaryId);
            }
        }
        for (Object[] row : beneficiaryRepository.findHouseholdMemberContributions(organizationId, projectId,
                fromDate, toDate)) {
            UUID householdId = asUuid(row[0]);
            UUID beneficiaryId = asUuid(row[1]);
            if (householdId == null || beneficiaryId == null
                    || !matchesZone(asUuid(row[2]), asUuid(row[3]), zoneId)) {
                continue;
            }
            households.add(householdId);
            memberIds.add(beneficiaryId);
            indirect.add(beneficiaryId);
        }
        for (UUID householdId : beneficiaryRepository.findValidatedHouseholdIds(organizationId, projectId,
                fromDate, toDate)) {
            if (householdId != null) {
                households.add(householdId);
            }
        }
    }

    @Transactional(readOnly = true)
    public String exportBeneficiaries(AuthenticatedUser actor, String q, UUID projectId, String type, String status,
            UUID zoneId, String ip, String ua) {
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        if (q != null && !q.isBlank() && !canReadBeneficiaryNominative(actor)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "L export nominatif requiert un droit dedie.");
        }
        List<Beneficiary> beneficiaries = beneficiaryRepository
                .findAll(beneficiarySpec(actor, q, projectId, type, status, zoneId),
                        Sort.by(Sort.Direction.ASC, "fullName"))
                .stream().limit(MAX_EXPORT_ROWS).toList();
        boolean nominative = canReadBeneficiaryNominative(actor);
        boolean sensitive = canReadBeneficiarySensitive(actor);
        StringBuilder csv = new StringBuilder();
        csv.append("id;status;fullName;birthDate;ageYears;gender;phone;nationalIdRef;villageId;")
                .append("vulnerabilityCategory;mergedIntoId\n");
        for (Beneficiary beneficiary : beneficiaries) {
            csv.append(csv(beneficiary.getId())).append(';')
                    .append(csv(beneficiary.getStatus())).append(';')
                    .append(csv(nominative ? beneficiary.getFullName() : MASKED_NAME)).append(';')
                    .append(csv(nominative ? beneficiary.getBirthDate() : null)).append(';')
                    .append(csv(nominative ? beneficiary.getAgeYears() : null)).append(';')
                    .append(csv(nominative ? beneficiary.getGender() : null)).append(';')
                    .append(csv(nominative ? beneficiary.getPhone() : null)).append(';')
                    .append(csv(nominative ? beneficiary.getNationalIdRef() : null)).append(';')
                    .append(csv(beneficiary.getVillage() == null ? null : beneficiary.getVillage().getId())).append(';')
                    .append(csv(sensitive && beneficiary.getVulnerabilityCategory() != null
                            ? beneficiary.getVulnerabilityCategory().name() : null)).append(';')
                    .append(csv(beneficiary.getMergedInto() == null ? null : beneficiary.getMergedInto().getId()))
                    .append('\n');
        }
        audit(actor, "BENEFICIARY_EXPORTED", "Beneficiary", null, ip, ua);
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String exportHouseholds(AuthenticatedUser actor, String q, UUID projectId, String status, UUID zoneId,
            String ip, String ua) {
        if (projectId != null) {
            scopeGuard.requireProject(actor.userId(), projectId);
        }
        if (q != null && !q.isBlank() && !canReadHouseholdNominative(actor)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "L export nominatif requiert un droit dedie.");
        }
        List<Household> households = householdRepository
                .findAll(householdSpec(actor, q, projectId, status, zoneId), Sort.by(Sort.Direction.ASC, "householdCode"))
                .stream().limit(MAX_EXPORT_ROWS).toList();
        boolean nominative = canReadHouseholdNominative(actor);
        StringBuilder csv = new StringBuilder();
        csv.append("id;householdCode;headName;headBeneficiaryId;villageId;status;size\n");
        for (Household household : households) {
            String headName = household.getHeadBeneficiary() != null ? household.getHeadBeneficiary().getFullName()
                    : household.getHeadName();
            csv.append(csv(household.getId())).append(';')
                    .append(csv(household.getHouseholdCode())).append(';')
                    .append(csv(nominative ? headName : MASKED_NAME)).append(';')
                    .append(csv(household.getHeadBeneficiary() == null ? null
                            : household.getHeadBeneficiary().getId())).append(';')
                    .append(csv(household.getVillage() == null ? null : household.getVillage().getId())).append(';')
                    .append(csv(household.getStatus())).append(';')
                    .append(memberRepository.countByHouseholdIdAndActiveTrue(household.getId()))
                    .append('\n');
        }
        audit(actor, "HOUSEHOLD_EXPORTED", "Household", null, ip, ua);
        return csv.toString();
    }

    // ---------------------------------------------------------------------
    // Specifications
    // ---------------------------------------------------------------------

    private Specification<Beneficiary> beneficiarySpec(AuthenticatedUser actor, String q, UUID projectId,
            String type, String status, UUID zoneId) {
        User user = currentUser(actor);
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("organization").get("id"), user.getOrganization().getId()));
            if (q != null && !q.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("fullName")),
                        "%" + q.toLowerCase(Locale.ROOT).trim() + "%"));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseBeneficiaryStatus(status)));
            }
            if (zoneId != null) {
                predicates.add(cb.equal(root.get("village").get("id"), zoneId));
            }
            Set<UUID> projectIds = new HashSet<>();
            if (projectId != null) {
                projectIds.add(projectId);
            } else if (restriction.isPresent()) {
                projectIds.addAll(restriction.get());
            }
            if (!projectIds.isEmpty()) {
                Subquery<UUID> enrollmentSubquery = query.subquery(UUID.class);
                Root<BeneficiaryProject> enrollment = enrollmentSubquery.from(BeneficiaryProject.class);
                enrollmentSubquery.select(enrollment.get("beneficiary").get("id"))
                        .where(enrollment.get("project").get("id").in(projectIds),
                                cb.equal(enrollment.get("status"), EnrollmentStatus.ACTIVE));
                Subquery<UUID> interventionSubquery = query.subquery(UUID.class);
                Root<Intervention> intervention = interventionSubquery.from(Intervention.class);
                interventionSubquery.select(intervention.get("beneficiary").get("id"))
                        .where(intervention.get("project").get("id").in(projectIds),
                                cb.equal(intervention.get("status"), InterventionStatus.VALIDATED));
                predicates.add(cb.or(root.get("id").in(enrollmentSubquery),
                        root.get("id").in(interventionSubquery)));
            }
            if (type != null && !type.isBlank()) {
                BeneficiaryType beneficiaryType = parseBeneficiaryType(type);
                Subquery<UUID> typeSubquery = query.subquery(UUID.class);
                Root<BeneficiaryProject> enrollment = typeSubquery.from(BeneficiaryProject.class);
                typeSubquery.select(enrollment.get("beneficiary").get("id"))
                        .where(cb.equal(enrollment.get("beneficiaryType"), beneficiaryType),
                                cb.equal(enrollment.get("status"), EnrollmentStatus.ACTIVE));
                predicates.add(root.get("id").in(typeSubquery));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<Household> householdSpec(AuthenticatedUser actor, String q, UUID projectId,
            String status, UUID zoneId) {
        User user = currentUser(actor);
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("organization").get("id"), user.getOrganization().getId()));
            if (q != null && !q.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("headName")),
                        "%" + q.toLowerCase(Locale.ROOT).trim() + "%"));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), parseHouseholdStatus(status)));
            }
            if (zoneId != null) {
                predicates.add(cb.equal(root.get("village").get("id"), zoneId));
            }
            Set<UUID> projectIds = new HashSet<>();
            if (projectId != null) {
                projectIds.add(projectId);
            } else if (restriction.isPresent()) {
                projectIds.addAll(restriction.get());
            }
            if (!projectIds.isEmpty()) {
                Subquery<UUID> interventionSubquery = query.subquery(UUID.class);
                Root<Intervention> intervention = interventionSubquery.from(Intervention.class);
                interventionSubquery.select(intervention.get("household").get("id"))
                        .where(intervention.get("project").get("id").in(projectIds),
                                cb.equal(intervention.get("status"), InterventionStatus.VALIDATED));
                Subquery<UUID> memberSubquery = query.subquery(UUID.class);
                Root<HouseholdMember> member = memberSubquery.from(HouseholdMember.class);
                memberSubquery.select(member.get("household").get("id"))
                        .where(member.get("active").in(true),
                                member.get("beneficiary").get("id").in(enrollmentBeneficiaries(query, cb, projectIds)));
                predicates.add(cb.or(root.get("id").in(interventionSubquery),
                        root.get("id").in(memberSubquery)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Subquery<UUID> enrollmentBeneficiaries(jakarta.persistence.criteria.CriteriaQuery<?> query,
            jakarta.persistence.criteria.CriteriaBuilder cb, Set<UUID> projectIds) {
        Subquery<UUID> subquery = query.subquery(UUID.class);
        Root<BeneficiaryProject> enrollment = subquery.from(BeneficiaryProject.class);
        subquery.select(enrollment.get("beneficiary").get("id"))
                .where(enrollment.get("project").get("id").in(projectIds),
                        cb.equal(enrollment.get("status"), EnrollmentStatus.ACTIVE));
        return subquery;
    }

    private DuplicateCase upsertDuplicateCase(Organization organization, AuthenticatedUser actor,
            Beneficiary beneficiary, Beneficiary candidate, Score score) {
        DuplicateCase duplicateCase = duplicateCaseRepository
                .findFirstByOrganizationIdAndStatusAndBeneficiaryIdAndCandidateId(organization.getId(),
                        DuplicateCaseStatus.OPEN, beneficiary.getId(), candidate.getId())
                .or(() -> duplicateCaseRepository
                        .findFirstByOrganizationIdAndStatusAndCandidateIdAndBeneficiaryId(organization.getId(),
                                DuplicateCaseStatus.OPEN, candidate.getId(), beneficiary.getId()))
                .orElseGet(() -> {
                    DuplicateCase created = new DuplicateCase(organization, beneficiary, candidate);
                    DuplicateCase saved = duplicateCaseRepository.save(created);
                    recordHistory(organization, actor.userId(), BeneficiaryHistorySubjectType.DUPLICATE_CASE,
                            saved.getId(), "OPENED", Map.of("beneficiaryId", beneficiary.getId(),
                                    "candidateBeneficiaryId", candidate.getId()));
                    return saved;
                });
        duplicateCase.setScore(BigDecimal.valueOf(score.value()));
        duplicateCase.setScoreReasons(toJson(score.reasons()));
        return duplicateCaseRepository.save(duplicateCase);
    }

    private Score scoreCandidate(Beneficiary existing, String name, LocalDate birthDate, Integer ageYears,
            String gender, String phone, String nationalIdRef, UUID villageId) {
        int value = 0;
        List<String> reasons = new ArrayList<>();
        String existingName = normalizeName(existing.getFullName());
        String candidateName = normalizeName(name);
        if (!existingName.isEmpty() && existingName.equals(candidateName)) {
            value += 50;
            reasons.add("NOM_IDENTIQUE");
        } else if (!existingName.isEmpty() && !candidateName.isEmpty()
                && (existingName.startsWith(candidateName) || candidateName.startsWith(existingName))) {
            value += 35;
            reasons.add("NOM_PROCHE");
        } else if (!existingName.isEmpty() && !candidateName.isEmpty()
                && (existingName.contains(candidateName) || candidateName.contains(existingName))) {
            value += 25;
            reasons.add("NOM_PARTIEL");
        }
        if (birthDate != null && birthDate.equals(existing.getBirthDate())) {
            value += 20;
            reasons.add("DATE_NAISSANCE_IDENTIQUE");
        } else if (ageYears != null && ageYears.equals(existing.getAgeYears())) {
            value += 10;
            reasons.add("AGE_IDENTIQUE");
        }
        if (phone != null && !phone.isBlank() && phone.equals(existing.getPhone())) {
            value += 15;
            reasons.add("TELEPHONE_IDENTIQUE");
        }
        if (nationalIdRef != null && !nationalIdRef.isBlank()
                && nationalIdRef.equals(existing.getNationalIdRef())) {
            value += 30;
            reasons.add("PIECE_IDENTITE_IDENTIQUE");
        }
        UUID existingVillageId = existing.getVillage() == null ? null : existing.getVillage().getId();
        if (villageId != null && villageId.equals(existingVillageId)) {
            value += 10;
            reasons.add("VILLAGE_IDENTIQUE");
        }
        if (gender != null && !gender.isBlank() && gender.equalsIgnoreCase(existing.getGender())) {
            value += 5;
            reasons.add("SEXE_IDENTIQUE");
        }
        return new Score(Math.min(value, 100), reasons);
    }

    // ---------------------------------------------------------------------
    // Vues et helpers
    // ---------------------------------------------------------------------

    private BeneficiaryView toBeneficiaryView(AuthenticatedUser actor, Beneficiary beneficiary) {
        boolean nominative = canReadBeneficiaryNominative(actor);
        boolean sensitive = canReadBeneficiarySensitive(actor);
        UUID villageId = beneficiary.getVillage() == null ? null : beneficiary.getVillage().getId();
        return new BeneficiaryView(
                beneficiary.getId(),
                beneficiary.getStatus().name(),
                nominative ? beneficiary.getFullName() : MASKED_NAME,
                nominative ? beneficiary.getBirthDate() : null,
                nominative ? beneficiary.getAgeYears() : null,
                nominative ? beneficiary.getGender() : null,
                nominative ? beneficiary.getPhone() : null,
                nominative ? beneficiary.getNationalIdRef() : null,
                villageId,
                sensitive && beneficiary.getVulnerabilityCategory() != null
                        ? beneficiary.getVulnerabilityCategory().name() : null,
                sensitive ? beneficiary.getVulnerabilityNotes() : null,
                beneficiary.getMergedInto() == null ? null : beneficiary.getMergedInto().getId(),
                beneficiary.getCreatedAt(),
                beneficiary.getUpdatedAt(),
                !nominative,
                !sensitive);
    }

    private HouseholdView toHouseholdView(AuthenticatedUser actor, Household household) {
        boolean nominative = canReadHouseholdNominative(actor);
        String headName = household.getHeadBeneficiary() != null
                ? household.getHeadBeneficiary().getFullName() : household.getHeadName();
        return new HouseholdView(
                household.getId(),
                household.getHouseholdCode(),
                nominative ? headName : MASKED_NAME,
                household.getHeadBeneficiary() == null ? null : household.getHeadBeneficiary().getId(),
                household.getVillage() == null ? null : household.getVillage().getId(),
                household.getStatus().name(),
                memberRepository.countByHouseholdIdAndActiveTrue(household.getId()),
                nominative ? household.getNotes() : null,
                household.getCreatedAt(),
                household.getUpdatedAt(),
                !nominative);
    }

    private HouseholdMemberView toMemberView(AuthenticatedUser actor, HouseholdMember member) {
        boolean nominative = canReadBeneficiaryNominative(actor);
        return new HouseholdMemberView(member.getId(), member.getHousehold().getId(),
                member.getBeneficiary().getId(),
                nominative ? member.getBeneficiary().getFullName() : MASKED_NAME,
                member.getRelationship(), member.getStartDate(), member.getEndDate(), member.isActive(), !nominative);
    }

    private BeneficiaryProjectView toEnrollmentView(BeneficiaryProject enrollment) {
        return new BeneficiaryProjectView(enrollment.getId(), enrollment.getBeneficiary().getId(),
                enrollment.getProject().getId(), enrollment.getDirectIndirect().name(),
                enrollment.getStatus().name(),
                enrollment.getBeneficiaryType() == null ? null : enrollment.getBeneficiaryType().name(),
                enrollment.getCategory(), enrollment.getZone() == null ? null : enrollment.getZone().getId(),
                enrollment.getExitDate(), enrollment.getNotes(), enrollment.getRegisteredAt(),
                enrollment.getUpdatedAt());
    }

    private InterventionView toInterventionView(AuthenticatedUser actor, Intervention intervention) {
        boolean nominative = canReadBeneficiaryNominative(actor);
        String beneficiaryName = intervention.getBeneficiary() == null ? null
                : nominative ? intervention.getBeneficiary().getFullName() : MASKED_NAME;
        return new InterventionView(intervention.getId(), intervention.getProject().getId(),
                intervention.getBeneficiary() == null ? null : intervention.getBeneficiary().getId(),
                beneficiaryName,
                intervention.getHousehold() == null ? null : intervention.getHousehold().getId(),
                intervention.getHousehold() == null ? null : intervention.getHousehold().getHouseholdCode(),
                intervention.getActivity() == null ? null : intervention.getActivity().getId(),
                intervention.getType(), intervention.getDirectIndirect().name(), intervention.getOccurredAt(),
                intervention.getZone() == null ? null : intervention.getZone().getId(),
                intervention.getQuantity(), intervention.getUnit(), intervention.getStatus().name(),
                fromJson(intervention.getEvidenceDocumentIds()),
                intervention.getResponsible() == null ? null : intervention.getResponsible().getId(),
                intervention.getCreatedBy() == null ? null : intervention.getCreatedBy().getId(),
                intervention.getSubmittedAt(), intervention.getValidatedAt(),
                intervention.getValidatedBy() == null ? null : intervention.getValidatedBy().getId(),
                intervention.getRejectionReason(), intervention.getCreatedAt(), intervention.getUpdatedAt(),
                !nominative);
    }

    private DuplicateCandidateView toDuplicateCandidateView(AuthenticatedUser actor, Beneficiary candidate,
            Score score, DuplicateCase duplicateCase) {
        boolean nominative = canReadBeneficiaryNominative(actor);
        return new DuplicateCandidateView(duplicateCase == null ? null : duplicateCase.getId(), candidate.getId(),
                nominative ? candidate.getFullName() : MASKED_NAME,
                nominative ? candidate.getAgeYears() : null,
                nominative ? candidate.getGender() : null,
                candidate.getVillage() == null ? null : candidate.getVillage().getId(),
                BigDecimal.valueOf(score.value()), score.reasons(),
                duplicateCase == null ? null : duplicateCase.getStatus().name(), !nominative);
    }

    private DuplicateCaseView toDuplicateCaseView(AuthenticatedUser actor, DuplicateCase duplicateCase) {
        boolean nominative = canReadBeneficiaryNominative(actor);
        return new DuplicateCaseView(duplicateCase.getId(), duplicateCase.getBeneficiary().getId(),
                nominative ? duplicateCase.getBeneficiary().getFullName() : MASKED_NAME,
                duplicateCase.getCandidate().getId(),
                nominative ? duplicateCase.getCandidate().getFullName() : MASKED_NAME,
                duplicateCase.getScore(), fromJsonStringList(duplicateCase.getScoreReasons()),
                duplicateCase.getStatus().name(),
                duplicateCase.getResolution() == null ? null : duplicateCase.getResolution().name(),
                duplicateCase.getSurvivor() == null ? null : duplicateCase.getSurvivor().getId(),
                duplicateCase.getMergedBeneficiary() == null ? null : duplicateCase.getMergedBeneficiary().getId(),
                duplicateCase.getNote(),
                duplicateCase.getResolvedBy() == null ? null : duplicateCase.getResolvedBy().getId(),
                duplicateCase.getResolvedAt(), duplicateCase.getCreatedAt(), duplicateCase.getUpdatedAt(),
                !nominative);
    }

    private BeneficiaryHistoryView toHistoryView(BeneficiaryHistory history) {
        return new BeneficiaryHistoryView(history.getId(), history.getSubjectType().name(), history.getSubjectId(),
                history.getAction(), fromJsonMap(history.getDetails()), history.getActorId(),
                history.getOccurredAt());
    }

    private HouseholdLineageView toLineageView(HouseholdLineage lineage) {
        return new HouseholdLineageView(lineage.getId(), lineage.getSourceHousehold().getId(),
                lineage.getTargetHousehold().getId(), lineage.getMemberId(), lineage.getBeneficiaryId(),
                lineage.getEventType(), lineage.getReason(), lineage.getCreatedBy(), lineage.getCreatedAt());
    }

    private Beneficiary requireBeneficiary(AuthenticatedUser actor, UUID id) {
        Beneficiary beneficiary = beneficiaryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, beneficiary.getOrganization().getId());
        if (!isBeneficiaryAccessible(actor, beneficiary)) {
            throw new NotFoundException(NOT_FOUND);
        }
        return beneficiary;
    }

    private Household requireHousehold(AuthenticatedUser actor, UUID id) {
        Household household = householdRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, household.getOrganization().getId());
        if (!isHouseholdAccessible(actor, household)) {
            throw new NotFoundException(NOT_FOUND);
        }
        return household;
    }

    private Intervention requireIntervention(AuthenticatedUser actor, UUID id) {
        Intervention intervention = interventionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), intervention.getProject().getId());
        requireSameOrganization(actor, intervention.getProject().getOrganization().getId());
        return intervention;
    }

    private boolean isBeneficiaryAccessible(AuthenticatedUser actor, Beneficiary beneficiary) {
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        if (restriction.isEmpty()) {
            return true;
        }
        Set<UUID> projectIds = restriction.get();
        boolean enrolled = beneficiaryProjectRepository.findByBeneficiaryId(beneficiary.getId()).stream()
                .anyMatch(enrollment -> enrollment.getStatus() == EnrollmentStatus.ACTIVE
                        && projectIds.contains(enrollment.getProject().getId()));
        if (enrolled) {
            return true;
        }
        return interventionRepository.findByBeneficiaryId(beneficiary.getId()).stream()
                .anyMatch(intervention -> projectIds.contains(intervention.getProject().getId()));
    }

    private boolean isHouseholdAccessible(AuthenticatedUser actor, Household household) {
        Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
        if (restriction.isEmpty()) {
            return true;
        }
        Set<UUID> projectIds = restriction.get();
        boolean throughIntervention = interventionRepository.findByHouseholdId(household.getId()).stream()
                .anyMatch(intervention -> projectIds.contains(intervention.getProject().getId()));
        if (throughIntervention) {
            return true;
        }
        return memberRepository.findByHouseholdId(household.getId()).stream()
                .map(HouseholdMember::getBeneficiary)
                .anyMatch(beneficiary -> isBeneficiaryAccessible(actor, beneficiary));
    }

    private void requireSameOrganization(AuthenticatedUser actor, UUID organizationId) {
        Organization organization = currentUser(actor).getOrganization();
        if (organizationId == null || organization == null || !organizationId.equals(organization.getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    private void requireProjectOrganization(AuthenticatedUser actor, ProjectRef project) {
        Organization organization = currentUser(actor).getOrganization();
        if (project.getOrganization() == null || organization == null
                || !project.getOrganization().getId().equals(organization.getId())) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    private void requirePermission(AuthenticatedUser actor, String permission) {
        if (!permissionEvaluator.hasPermission(actor.userId(), permission)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : " + permission);
        }
    }

    private User currentUser(AuthenticatedUser actor) {
        return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private void audit(AuthenticatedUser actor, String action, String entityType, String entityId, String ip,
            String userAgent) {
        auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS,
                null, entityType, entityId, ip, userAgent);
    }

    private void recordHistory(Organization organization, UUID actorId,
            BeneficiaryHistorySubjectType subjectType, UUID subjectId, String action, Map<String, Object> details) {
        historyRepository.save(new BeneficiaryHistory(organization, subjectType, subjectId, action,
                toJson(details), actorId));
    }

    private void applyBeneficiary(Beneficiary beneficiary, AuthenticatedUser actor, LocalDate birthDate,
            Integer ageYears, String gender, String phone, String nationalIdRef, UUID villageId,
            String vulnerabilityCategory, String vulnerabilityNotes, boolean create) {
        if (birthDate != null) {
            beneficiary.setBirthDate(birthDate);
        }
        if (ageYears != null) {
            beneficiary.setAgeYears(ageYears);
        }
        if (gender != null) {
            beneficiary.setGender(trimToNull(gender));
        }
        if (phone != null) {
            beneficiary.setPhone(trimToNull(phone));
        }
        if (nationalIdRef != null) {
            beneficiary.setNationalIdRef(trimToNull(nationalIdRef));
        }
        if (villageId != null) {
            beneficiary.setVillage(villageRepository.findById(villageId)
                    .orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        }
        boolean hasSensitive = (vulnerabilityCategory != null && !vulnerabilityCategory.isBlank())
                || (vulnerabilityNotes != null && !vulnerabilityNotes.isBlank());
        if (hasSensitive && !canReadBeneficiarySensitive(actor)) {
            throw new ApiException(ErrorCode.ACCESS_DENIED,
                    "Votre profil ne peut pas saisir la vulnérabilité (donnée sensible) : laissez ce champ vide, le SE la complétera.");
        }
        if (vulnerabilityCategory != null) {
            beneficiary.setVulnerabilityCategory(parseVulnerabilityCategory(vulnerabilityCategory));
        }
        if (vulnerabilityNotes != null) {
            beneficiary.setVulnerabilityNotes(trimToNull(vulnerabilityNotes));
        }
        if (create && beneficiary.getStatus() == null) {
            beneficiary.setStatus(BeneficiaryStatus.ACTIVE);
        }
    }

    private void validateIdentity(LocalDate birthDate, Integer ageYears) {
        if (birthDate != null && birthDate.isAfter(LocalDate.now())) {
            throw new ValidationException("birthDate", "date de naissance future");
        }
        if (ageYears != null && (ageYears < 0 || ageYears > 150)) {
            throw new ValidationException("ageYears", "age hors limites");
        }
    }

    private ProjectZone resolveZone(ProjectRef project, UUID zoneId) {
        if (zoneId == null) {
            return null;
        }
        ProjectZone zone = zoneRepository.findById(zoneId)
                .orElseThrow(() -> new ValidationException("zoneId", "zone introuvable"));
        if (zone.getProject() == null || !zone.getProject().getId().equals(project.getId())) {
            throw new ValidationException("zoneId", "zone hors projet");
        }
        return zone;
    }

    private void closeMemberInternal(HouseholdMember member, LocalDate endDate) {
        member.setActive(false);
        member.setEndDate(endDate);
        memberRepository.save(member);
    }

    private boolean canReadBeneficiaryNominative(AuthenticatedUser actor) {
        return permissionEvaluator.hasPermission(actor.userId(), "beneficiary:read_nominative");
    }

    private boolean canReadBeneficiarySensitive(AuthenticatedUser actor) {
        return permissionEvaluator.hasPermission(actor.userId(), "beneficiary:read_sensitive");
    }

    private boolean canReadHouseholdNominative(AuthenticatedUser actor) {
        return permissionEvaluator.hasPermission(actor.userId(), "household:read_nominative");
    }

    private static boolean sameOrganization(User user, Organization organization) {
        return user != null && organization != null && user.getOrganization() != null
                && user.getOrganization().getId().equals(organization.getId());
    }

    private static String normalizeRelationship(String relationship) {
        if (relationship == null || relationship.isBlank()) {
            return "MEMBER";
        }
        String value = relationship.trim().toUpperCase(Locale.ROOT);
        if (!RELATIONSHIPS.contains(value)) {
            throw new ValidationException("relationship", "relation invalide");
        }
        return value;
    }

    private static String normalizeName(String value) {
        if (value == null) {
            return "";
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return normalized;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static boolean matchesZone(UUID zoneId, UUID villageId, UUID filter) {
        return filter == null || filter.equals(zoneId) || filter.equals(villageId);
    }

    private static UUID asUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private static DirectIndirect parseDirectIndirect(String value) {
        try {
            return DirectIndirect.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("directIndirect", "invalide");
        }
    }

    private static BeneficiaryStatus parseBeneficiaryStatus(String value) {
        try {
            return BeneficiaryStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("status", "invalide");
        }
    }

    private static HouseholdStatus parseHouseholdStatus(String value) {
        try {
            return HouseholdStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("status", "invalide");
        }
    }

    private static EnrollmentStatus parseEnrollmentStatus(String value) {
        try {
            return EnrollmentStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("status", "invalide");
        }
    }

    private static BeneficiaryType parseBeneficiaryType(String value) {
        try {
            return BeneficiaryType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("beneficiaryType", "invalide");
        }
    }

    private static BeneficiaryType parseBeneficiaryTypeOrNull(String value) {
        return value == null || value.isBlank() ? null : parseBeneficiaryType(value);
    }

    private static VulnerabilityCategory parseVulnerabilityCategory(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return VulnerabilityCategory.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("vulnerabilityCategory", "invalide");
        }
    }

    private static InterventionStatus parseInterventionStatus(String value) {
        try {
            return InterventionStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("status", "invalide");
        }
    }

    private static DuplicateResolution parseResolution(String value) {
        try {
            return DuplicateResolution.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("decision", "invalide");
        }
    }

    private static DuplicateCaseStatus parseDuplicateCaseStatus(String value) {
        try {
            return DuplicateCaseStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            throw new ValidationException("status", "invalide");
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            return "{}";
        }
    }

    private List<UUID> fromJson(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            List<UUID> parsed = objectMapper.readValue(value, new TypeReference<List<UUID>>() {
            });
            return parsed == null ? List.of() : parsed;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private List<String> fromJsonStringList(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            List<String> parsed = objectMapper.readValue(value, new TypeReference<List<String>>() {
            });
            return parsed == null ? List.of() : parsed;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private Map<String, Object> fromJsonMap(String value) {
        if (value == null || value.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(value,
                    new TypeReference<LinkedHashMap<String, Object>>() {
                    });
            return parsed == null ? Map.of() : parsed;
        } catch (Exception exception) {
            return Map.of();
        }
    }

    private static String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString().replace("\"", "\"\"");
        if (text.contains(";") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text + "\"";
        }
        return text;
    }

    private record Score(int value, List<String> reasons) {
    }
}
