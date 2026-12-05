// Service applicatif M8 : beneficiaires, menages, interventions, doublons.
package com.ong.se.beneficiary.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.beneficiary.api.dto.BeneficiaryProjectRequest;
import com.ong.se.beneficiary.api.dto.BeneficiaryView;
import com.ong.se.beneficiary.api.dto.CreateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.CreateHouseholdRequest;
import com.ong.se.beneficiary.api.dto.CreateInterventionRequest;
import com.ong.se.beneficiary.api.dto.DuplicateCaseView;
import com.ong.se.beneficiary.api.dto.DuplicateCheckRequest;
import com.ong.se.beneficiary.api.dto.HouseholdMemberRequest;
import com.ong.se.beneficiary.api.dto.HouseholdMemberView;
import com.ong.se.beneficiary.api.dto.HouseholdView;
import com.ong.se.beneficiary.api.dto.InterventionView;
import com.ong.se.beneficiary.api.dto.ResolveDuplicateRequest;
import com.ong.se.beneficiary.api.dto.UpdateBeneficiaryRequest;
import com.ong.se.beneficiary.api.dto.UpdateInterventionRequest;
import com.ong.se.beneficiary.domain.Beneficiary;
import com.ong.se.beneficiary.domain.BeneficiaryProject;
import com.ong.se.beneficiary.domain.DirectIndirect;
import com.ong.se.beneficiary.domain.DuplicateCase;
import com.ong.se.beneficiary.domain.DuplicateCaseStatus;
import com.ong.se.beneficiary.domain.DuplicateResolution;
import com.ong.se.beneficiary.domain.Household;
import com.ong.se.beneficiary.domain.HouseholdMember;
import com.ong.se.beneficiary.domain.Intervention;
import com.ong.se.beneficiary.domain.InterventionStatus;
import com.ong.se.beneficiary.infrastructure.BeneficiaryProjectRepository;
import com.ong.se.beneficiary.infrastructure.BeneficiaryRepository;
import com.ong.se.beneficiary.infrastructure.DuplicateCaseRepository;
import com.ong.se.beneficiary.infrastructure.HouseholdMemberRepository;
import com.ong.se.beneficiary.domain.HouseholdLineage;
import com.ong.se.beneficiary.infrastructure.HouseholdLineageRepository;
import com.ong.se.beneficiary.api.dto.HouseholdLineageView;
import com.ong.se.beneficiary.api.dto.SplitHouseholdRequest;
import com.ong.se.beneficiary.api.dto.SplitHouseholdResult;
import com.ong.se.beneficiary.api.dto.TransferMemberRequest;
import com.ong.se.beneficiary.infrastructure.HouseholdRepository;
import com.ong.se.beneficiary.infrastructure.InterventionRepository;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

import jakarta.persistence.criteria.Predicate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class BeneficiaryService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final BeneficiaryRepository beneficiaryRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final HouseholdLineageRepository lineageRepository;
    private final BeneficiaryProjectRepository beneficiaryProjectRepository;
    private final InterventionRepository interventionRepository;
    private final DuplicateCaseRepository duplicateCaseRepository;
    private final ProjectRefRepository projectRepository;
    private final ProjectActivityRepository activityRepository;
    private final VillageRepository villageRepository;
    private final UserRepository userRepository;
    private final ScopeGuard scopeGuard;
    private final PermissionEvaluator permissionEvaluator;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private static final String MASKED_NAME = "***";

    public BeneficiaryService(BeneficiaryRepository beneficiaryRepository, HouseholdRepository householdRepository, HouseholdMemberRepository memberRepository, HouseholdLineageRepository lineageRepository, BeneficiaryProjectRepository beneficiaryProjectRepository, InterventionRepository interventionRepository, DuplicateCaseRepository duplicateCaseRepository, ProjectRefRepository projectRepository, ProjectActivityRepository activityRepository, VillageRepository villageRepository, UserRepository userRepository, ScopeGuard scopeGuard, PermissionEvaluator permissionEvaluator, AuditService auditService, ObjectMapper objectMapper) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.householdRepository = householdRepository;
        this.memberRepository = memberRepository;
        this.lineageRepository = lineageRepository;
        this.beneficiaryProjectRepository = beneficiaryProjectRepository;
        this.interventionRepository = interventionRepository;
        this.duplicateCaseRepository = duplicateCaseRepository;
        this.projectRepository = projectRepository;
        this.activityRepository = activityRepository;
        this.villageRepository = villageRepository;
        this.userRepository = userRepository;
        this.scopeGuard = scopeGuard;
        this.permissionEvaluator = permissionEvaluator;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public BeneficiaryView createBeneficiary(AuthenticatedUser actor, CreateBeneficiaryRequest req, String ip, String ua) {
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Beneficiary b = new Beneficiary(user.getOrganization(), req.fullName().trim());
        applyBeneficiary(b, req.birthDate(), req.gender(), req.phone(), req.nationalIdRef(), req.villageId());
        beneficiaryRepository.save(b);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "BENEFICIARY_CREATED", AuditService.OUTCOME_SUCCESS, null, "Beneficiary", b.getId().toString(), ip, ua);
        return toBeneficiaryView(b, canReadBeneficiaryNominative(actor));
    }

    @Transactional(readOnly = true)
    public Page<BeneficiaryView> listBeneficiaries(AuthenticatedUser actor, String q, UUID projectId, String type, UUID zoneId, Pageable pageable) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Specification<Beneficiary> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("organization").get("id"), user.getOrganization().getId()));
            if (q != null && !q.isBlank()) ps.add(cb.like(cb.lower(root.get("fullName")), "%" + q.toLowerCase().trim() + "%"));
            if (zoneId != null) ps.add(cb.equal(root.get("village").get("id"), zoneId));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return beneficiaryRepository.findAll(spec, pageable)
                .map(b -> toBeneficiaryView(b, canReadBeneficiaryNominative(actor)));
    }

    @Transactional(readOnly = true)
    public BeneficiaryView getBeneficiary(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Beneficiary b = requireBeneficiary(actor, id);
        boolean nominative = canReadBeneficiaryNominative(actor);
        auditService.record(AuditService.ACTOR_USER, actor.userId(),
                nominative ? "BENEFICIARY_READ_NOMINATIVE" : "BENEFICIARY_READ",
                AuditService.OUTCOME_SUCCESS, null, "Beneficiary", b.getId().toString(), ip, ua);
        return toBeneficiaryView(b, nominative);
    }

    @Transactional
    public BeneficiaryView updateBeneficiary(AuthenticatedUser actor, UUID id, UpdateBeneficiaryRequest req, String ip, String ua) {
        Beneficiary b = requireBeneficiary(actor, id);
        if (req.fullName() != null && !req.fullName().isBlank()) b.setFullName(req.fullName().trim());
        applyBeneficiary(b, req.birthDate(), req.gender(), req.phone(), req.nationalIdRef(), req.villageId());
        beneficiaryRepository.save(b);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "BENEFICIARY_UPDATED", AuditService.OUTCOME_SUCCESS, null, "Beneficiary", b.getId().toString(), ip, ua);
        return toBeneficiaryView(b, canReadBeneficiaryNominative(actor));
    }

    @Transactional
    public List<BeneficiaryView> duplicateCheck(AuthenticatedUser actor, DuplicateCheckRequest req, String ip, String ua) {
        if (req == null || req.candidate() == null || req.candidate().fullName() == null || req.candidate().fullName().isBlank())
            throw new ValidationException("candidate.fullName", "requis");
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        String name = req.candidate().fullName().toLowerCase().trim();
        List<Beneficiary> candidates = beneficiaryRepository.findAll((root, query, cb) -> cb.and(cb.equal(root.get("organization").get("id"), user.getOrganization().getId()), cb.like(cb.lower(root.get("fullName")), "%" + name + "%")));
        for (Beneficiary c : candidates) {
            DuplicateCase dc = new DuplicateCase(user.getOrganization(), c, c);
            dc.setScore(BigDecimal.valueOf(50));
            // MVP: on ne cree pas de self-case; cas reels crees lors d'un rapprochement explicite. On garde la recherche.
        }
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "BENEFICIARY_DUPLICATE_CHECK", AuditService.OUTCOME_SUCCESS, null, "Beneficiary", null, ip, ua);
        boolean nominative = canReadBeneficiaryNominative(actor);
        return candidates.stream().limit(10).map(c -> toBeneficiaryView(c, nominative)).toList();
    }

    @Transactional(readOnly = true)
    public List<InterventionView> beneficiaryHistory(AuthenticatedUser actor, UUID beneficiaryId) {
        requireBeneficiary(actor, beneficiaryId);
        return interventionRepository.findAll((root, query, cb) -> cb.equal(root.get("beneficiary").get("id"), beneficiaryId))
                .stream().map(this::toInterventionView).toList();
    }

    @Transactional
    public HouseholdView createHousehold(AuthenticatedUser actor, CreateHouseholdRequest req, String ip, String ua) {
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Household h = new Household(user.getOrganization());
        h.setHouseholdCode(req.householdCode());
        h.setHeadName(req.headName());
        if (req.villageId() != null) h.setVillage(villageRepository.findById(req.villageId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        householdRepository.save(h);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "HOUSEHOLD_CREATED", AuditService.OUTCOME_SUCCESS, null, "Household", h.getId().toString(), ip, ua);
        return toHouseholdView(h, canReadHouseholdNominative(actor));
    }

    @Transactional(readOnly = true)
    public Page<HouseholdView> listHouseholds(AuthenticatedUser actor, String q, UUID projectId, UUID zoneId, Pageable pageable) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Specification<Household> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("organization").get("id"), user.getOrganization().getId()));
            if (q != null && !q.isBlank()) ps.add(cb.like(cb.lower(root.get("headName")), "%" + q.toLowerCase().trim() + "%"));
            if (zoneId != null) ps.add(cb.equal(root.get("village").get("id"), zoneId));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return householdRepository.findAll(spec, pageable)
                .map(h -> toHouseholdView(h, canReadHouseholdNominative(actor)));
    }

    @Transactional(readOnly = true)
    public HouseholdView getHousehold(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Household h = requireHousehold(actor, id);
        boolean nominative = canReadHouseholdNominative(actor);
        auditService.record(AuditService.ACTOR_USER, actor.userId(),
                nominative ? "HOUSEHOLD_READ_NOMINATIVE" : "HOUSEHOLD_READ",
                AuditService.OUTCOME_SUCCESS, null, "Household", h.getId().toString(), ip, ua);
        return toHouseholdView(h, nominative);
    }

    @Transactional
    public HouseholdView updateHousehold(AuthenticatedUser actor, UUID id, CreateHouseholdRequest req, String ip, String ua) {
        Household h = requireHousehold(actor, id);
        if (req.householdCode() != null) h.setHouseholdCode(req.householdCode());
        if (req.headName() != null) h.setHeadName(req.headName());
        if (req.villageId() != null) h.setVillage(villageRepository.findById(req.villageId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        householdRepository.save(h);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "HOUSEHOLD_UPDATED", AuditService.OUTCOME_SUCCESS, null, "Household", h.getId().toString(), ip, ua);
        return toHouseholdView(h, canReadHouseholdNominative(actor));
    }

    @Transactional
    public HouseholdMemberView addMember(AuthenticatedUser actor, UUID householdId, HouseholdMemberRequest req, String ip, String ua) {
        Household h = requireHousehold(actor, householdId);
        Beneficiary b = requireBeneficiary(actor, req.beneficiaryId());
        HouseholdMember m = new HouseholdMember(h, b);
        m.setRelationship(req.relationship());
        m.setStartDate(req.startDate());
        memberRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "HOUSEHOLD_MEMBER_ADDED", AuditService.OUTCOME_SUCCESS, null, "HouseholdMember", m.getId().toString(), ip, ua);
        return toMemberView(m);
    }

    @Transactional
    public void closeMember(AuthenticatedUser actor, UUID householdId, UUID memberId, String ip, String ua) {
        requireHousehold(actor, householdId);
        HouseholdMember m = memberRepository.findById(memberId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!m.getHousehold().getId().equals(householdId)) throw new NotFoundException(NOT_FOUND);
        requireSameOrganization(actor, m.getBeneficiary().getOrganization().getId());
        m.setActive(false);
        m.setEndDate(java.time.LocalDate.now());
        memberRepository.save(m);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "HOUSEHOLD_MEMBER_CLOSED", AuditService.OUTCOME_SUCCESS, null, "HouseholdMember", m.getId().toString(), ip, ua);
    }

    @Transactional(readOnly = true)
    public List<HouseholdMemberView> householdHistory(AuthenticatedUser actor, UUID householdId) {
        requireHousehold(actor, householdId);
        return memberRepository.findByHouseholdId(householdId).stream().map(this::toMemberView).toList();
    }

    @Transactional
    public void enrollBeneficiaryProject(AuthenticatedUser actor, UUID beneficiaryId, BeneficiaryProjectRequest req, String ip, String ua) {
        Beneficiary b = requireBeneficiary(actor, beneficiaryId);
        scopeGuard.requireProject(actor.userId(), req.projectId());
        var project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        DirectIndirect di = parseDirectIndirect(req.directIndirect());
        BeneficiaryProject bp = beneficiaryProjectRepository.findByBeneficiaryIdAndProjectId(beneficiaryId, req.projectId()).orElse(new BeneficiaryProject(b, project, di));
        bp.setDirectIndirect(di);
        bp.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        beneficiaryProjectRepository.save(bp);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "BENEFICIARY_PROJECT_ENROLLED", AuditService.OUTCOME_SUCCESS, null, "BeneficiaryProject", bp.getId().toString(), ip, ua);
    }

    @Transactional
    public InterventionView createIntervention(AuthenticatedUser actor, CreateInterventionRequest req, String ip, String ua) {
        scopeGuard.requireProject(actor.userId(), req.projectId());
        var project = projectRepository.findById(req.projectId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Intervention i = new Intervention(project, req.type().trim(), parseDirectIndirect(req.directIndirect()), req.occurredAt());
        if (req.beneficiaryId() != null) i.setBeneficiary(requireBeneficiary(actor, req.beneficiaryId()));
        if (req.householdId() != null) i.setHousehold(requireHousehold(actor, req.householdId()));
        if (req.activityId() != null) i.setActivity(activityRepository.findById(req.activityId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        i.setQuantity(req.quantity());
        i.setUnit(req.unit());
        i.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        i.setCreatedBy(userRepository.findById(actor.userId()).orElse(null));
        interventionRepository.save(i);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "INTERVENTION_CREATED", AuditService.OUTCOME_SUCCESS, null, "Intervention", i.getId().toString(), ip, ua);
        return toInterventionView(i);
    }

    @Transactional(readOnly = true)
    public Page<InterventionView> listInterventions(AuthenticatedUser actor, UUID beneficiaryId, UUID householdId, UUID projectId, String type, java.time.LocalDate from, java.time.LocalDate to, Pageable pageable) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        UUID organizationId = userRepository.findById(actor.userId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND)).getOrganization().getId();
        Specification<Intervention> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("project").get("organization").get("id"), organizationId));
            if (beneficiaryId != null) ps.add(cb.equal(root.get("beneficiary").get("id"), beneficiaryId));
            if (householdId != null) ps.add(cb.equal(root.get("household").get("id"), householdId));
            if (projectId != null) ps.add(cb.equal(root.get("project").get("id"), projectId));
            if (type != null && !type.isBlank()) ps.add(cb.equal(root.get("type"), type));
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            if (to != null) ps.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        return interventionRepository.findAll(spec, pageable).map(this::toInterventionView);
    }

    @Transactional(readOnly = true)
    public InterventionView getIntervention(AuthenticatedUser actor, UUID id) {
        Intervention i = interventionRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), i.getProject().getId());
        return toInterventionView(i);
    }

    @Transactional
    public InterventionView updateIntervention(AuthenticatedUser actor, UUID id, UpdateInterventionRequest req, String ip, String ua) {
        Intervention i = interventionRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), i.getProject().getId());
        if (i.getStatus() == InterventionStatus.VALIDATED) throw new ApiException(ErrorCode.CONFLICT, "Intervention validee non modifiable");
        if (req.type() != null && !req.type().isBlank()) i.setType(req.type().trim());
        if (req.directIndirect() != null && !req.directIndirect().isBlank()) i.setDirectIndirect(parseDirectIndirect(req.directIndirect()));
        if (req.occurredAt() != null) i.setOccurredAt(req.occurredAt());
        if (req.quantity() != null) i.setQuantity(req.quantity());
        if (req.unit() != null) i.setUnit(req.unit());
        if (req.status() != null && !req.status().isBlank()) i.setStatus(parseInterventionStatus(req.status()));
        if (req.evidenceDocumentIds() != null) i.setEvidenceDocumentIds(toJson(req.evidenceDocumentIds()));
        interventionRepository.save(i);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "INTERVENTION_UPDATED", AuditService.OUTCOME_SUCCESS, null, "Intervention", i.getId().toString(), ip, ua);
        return toInterventionView(i);
    }

    @Transactional
    public InterventionView validateIntervention(AuthenticatedUser actor, UUID id, String ip, String ua) {
        Intervention i = interventionRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        scopeGuard.requireProject(actor.userId(), i.getProject().getId());
        i.setStatus(InterventionStatus.VALIDATED);
        interventionRepository.save(i);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "INTERVENTION_VALIDATED", AuditService.OUTCOME_SUCCESS, null, "Intervention", i.getId().toString(), ip, ua);
        return toInterventionView(i);
    }

    @Transactional(readOnly = true)
    public long uniqueBeneficiaryCount(AuthenticatedUser actor, UUID projectId) {
        if (projectId != null) scopeGuard.requireProject(actor.userId(), projectId);
        if (projectId != null) return interventionRepository.countDistinctBeneficiariesByProjectId(projectId);
        UUID organizationId = userRepository.findById(actor.userId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND)).getOrganization().getId();
        return beneficiaryRepository.count((root, query, cb) ->
                cb.equal(root.get("organization").get("id"), organizationId));
    }

    @Transactional(readOnly = true)
    public Page<DuplicateCaseView> listDuplicates(AuthenticatedUser actor, Pageable pageable) {
        UUID organizationId = userRepository.findById(actor.userId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND)).getOrganization().getId();
        Specification<DuplicateCase> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("organization").get("id"), organizationId),
                cb.equal(root.get("status"), DuplicateCaseStatus.OPEN));
        return duplicateCaseRepository.findAll(spec, pageable).map(this::toDuplicateView);
    }

    @Transactional
    public DuplicateCaseView resolveDuplicate(AuthenticatedUser actor, UUID caseId, ResolveDuplicateRequest req, String ip, String ua) {
        DuplicateCase c = duplicateCaseRepository.findById(caseId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, c.getOrganization().getId());
        DuplicateResolution resolution = parseResolution(req.decision());
        c.setStatus(DuplicateCaseStatus.RESOLVED);
        c.setResolution(resolution);
        c.setResolvedBy(userRepository.findById(actor.userId()).orElse(null));
        c.setResolvedAt(Instant.now());
        c.setNote(req.note());
        duplicateCaseRepository.save(c);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "DUPLICATE_CASE_RESOLVED", AuditService.OUTCOME_SUCCESS, resolution.name(), "DuplicateCase", c.getId().toString(), ip, ua);
        return toDuplicateView(c);
    }

    private void applyBeneficiary(Beneficiary b, java.time.LocalDate birthDate, String gender, String phone, String nationalIdRef, UUID villageId) {
        if (birthDate != null) b.setBirthDate(birthDate);
        if (gender != null) b.setGender(gender);
        if (phone != null) b.setPhone(phone);
        if (nationalIdRef != null) b.setNationalIdRef(nationalIdRef);
        if (villageId != null) b.setVillage(villageRepository.findById(villageId).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
    }
    private boolean canReadBeneficiaryNominative(AuthenticatedUser actor) {
        return permissionEvaluator.hasPermission(actor.userId(), "beneficiary:read_nominative");
    }

    private boolean canReadHouseholdNominative(AuthenticatedUser actor) {
        return permissionEvaluator.hasPermission(actor.userId(), "household:read_nominative");
    }

    private void requireSameOrganization(AuthenticatedUser actor, UUID organizationId) {
        UUID actorOrganization = userRepository.findById(actor.userId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND)).getOrganization().getId();
        if (organizationId == null || !organizationId.equals(actorOrganization)) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    private Beneficiary requireBeneficiary(AuthenticatedUser actor, UUID id) {
        Beneficiary beneficiary = beneficiaryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, beneficiary.getOrganization().getId());
        return beneficiary;
    }

    private Household requireHousehold(AuthenticatedUser actor, UUID id) {
        Household household = householdRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        requireSameOrganization(actor, household.getOrganization().getId());
        return household;
    }

    /** M8-V01 : le nom et les attributs nominatifs ne sortent que sur droit explicite. */
    private BeneficiaryView toBeneficiaryView(Beneficiary b, boolean nominative) {
        UUID villageId = b.getVillage() == null ? null : b.getVillage().getId();
        if (!nominative) {
            return new BeneficiaryView(b.getId(), MASKED_NAME, null, null, null, null, villageId, b.getCreatedAt());
        }
        return new BeneficiaryView(b.getId(), b.getFullName(), b.getBirthDate(), b.getGender(), b.getPhone(),
                b.getNationalIdRef(), villageId, b.getCreatedAt());
    }

    private HouseholdView toHouseholdView(Household h, boolean nominative) {
        UUID villageId = h.getVillage() == null ? null : h.getVillage().getId();
        return new HouseholdView(h.getId(), h.getHouseholdCode(), nominative ? h.getHeadName() : MASKED_NAME,
                villageId, h.getCreatedAt());
    }

    @Transactional
    public SplitHouseholdResult splitHousehold(AuthenticatedUser actor, UUID householdId, SplitHouseholdRequest req, String ip, String ua) {
        Household source = requireHousehold(actor, householdId);
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Household target = new Household(source.getOrganization() == null ? user.getOrganization() : source.getOrganization());
        target.setHouseholdCode(req.newHouseholdCode());
        target.setHeadName(req.newHeadName());
        if (req.newVillageId() != null) target.setVillage(villageRepository.findById(req.newVillageId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        else target.setVillage(source.getVillage());
        householdRepository.save(target);
        List<HouseholdMemberView> moved = new java.util.ArrayList<>();
        for (UUID memberId : req.memberIds()) {
            HouseholdMember m = memberRepository.findById(memberId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
            if (!m.getHousehold().getId().equals(source.getId())) throw new ValidationException("memberIds", "membre hors ménage source");
            requireSameOrganization(actor, m.getBeneficiary().getOrganization().getId());
            m.setActive(false);
            m.setEndDate(java.time.LocalDate.now());
            memberRepository.save(m);
            HouseholdMember nm = new HouseholdMember(target, m.getBeneficiary());
            nm.setRelationship(m.getRelationship());
            nm.setStartDate(java.time.LocalDate.now());
            memberRepository.save(nm);
            HouseholdLineage lineage = new HouseholdLineage(source, target, "SPLIT");
            lineage.setMemberId(nm.getId());
            lineage.setBeneficiaryId(m.getBeneficiary().getId());
            lineage.setReason(req.reason());
            lineage.setCreatedBy(actor.userId());
            lineageRepository.save(lineage);
            moved.add(toMemberView(nm));
        }
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "HOUSEHOLD_SPLIT", AuditService.OUTCOME_SUCCESS, null, "Household", source.getId().toString(), ip, ua);
        boolean householdNominative = canReadHouseholdNominative(actor);
        return new SplitHouseholdResult(toHouseholdView(source, householdNominative),
                toHouseholdView(target, householdNominative), moved);
    }

    @Transactional
    public HouseholdMemberView transferMember(AuthenticatedUser actor, UUID householdId, TransferMemberRequest req, String ip, String ua) {
        Household source = requireHousehold(actor, householdId);
        Household target = requireHousehold(actor, req.targetHouseholdId());
        HouseholdMember m = memberRepository.findById(req.memberId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (!m.getHousehold().getId().equals(source.getId())) throw new NotFoundException(NOT_FOUND);
        requireSameOrganization(actor, m.getBeneficiary().getOrganization().getId());
        m.setActive(false);
        m.setEndDate(java.time.LocalDate.now());
        memberRepository.save(m);
        HouseholdMember nm = new HouseholdMember(target, m.getBeneficiary());
        nm.setRelationship(req.relationship() != null ? req.relationship() : m.getRelationship());
        nm.setStartDate(java.time.LocalDate.now());
        memberRepository.save(nm);
        HouseholdLineage lineage = new HouseholdLineage(source, target, "TRANSFER");
        lineage.setMemberId(nm.getId());
        lineage.setBeneficiaryId(m.getBeneficiary().getId());
        lineage.setReason(req.reason());
        lineage.setCreatedBy(actor.userId());
        lineageRepository.save(lineage);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "HOUSEHOLD_MEMBER_TRANSFERRED", AuditService.OUTCOME_SUCCESS, null, "HouseholdMember", nm.getId().toString(), ip, ua);
        return toMemberView(nm);
    }

    @Transactional(readOnly = true)
    public List<HouseholdLineageView> householdLineage(AuthenticatedUser actor, UUID householdId) {
        requireHousehold(actor, householdId);
        return lineageRepository.findBySourceHouseholdIdOrTargetHouseholdIdOrderByCreatedAtDesc(householdId, householdId)
                .stream().map(this::toLineageView).toList();
    }

    private HouseholdLineageView toLineageView(HouseholdLineage l) {
        return new HouseholdLineageView(l.getId(), l.getSourceHousehold().getId(), l.getTargetHousehold().getId(), l.getMemberId(), l.getBeneficiaryId(), l.getEventType(), l.getReason(), l.getCreatedBy(), l.getCreatedAt());
    }
    private HouseholdMemberView toMemberView(HouseholdMember m) {
        return new HouseholdMemberView(m.getId(), m.getHousehold().getId(), m.getBeneficiary().getId(), m.getRelationship(), m.getStartDate(), m.getEndDate(), m.isActive());
    }
    private InterventionView toInterventionView(Intervention i) {
        List<UUID> ev = fromJson(i.getEvidenceDocumentIds());
        return new InterventionView(i.getId(), i.getProject().getId(), i.getBeneficiary() == null ? null : i.getBeneficiary().getId(), i.getHousehold() == null ? null : i.getHousehold().getId(), i.getActivity() == null ? null : i.getActivity().getId(), i.getType(), i.getDirectIndirect().name(), i.getOccurredAt(), i.getQuantity(), i.getUnit(), i.getStatus().name(), ev, i.getCreatedAt());
    }
    private DuplicateCaseView toDuplicateView(DuplicateCase c) {
        return new DuplicateCaseView(c.getId(), c.getBeneficiary().getId(), c.getCandidate().getId(), c.getScore(), c.getStatus().name(), c.getResolution() == null ? null : c.getResolution().name());
    }
    private static DirectIndirect parseDirectIndirect(String v) {
        try { return DirectIndirect.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("directIndirect", "invalide"); }
    }
    private static InterventionStatus parseInterventionStatus(String v) {
        try { return InterventionStatus.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("status", "invalide"); }
    }
    private static DuplicateResolution parseResolution(String v) {
        try { return DuplicateResolution.valueOf(v.trim().toUpperCase()); } catch (Exception e) { throw new ValidationException("decision", "invalide"); }
    }
    private String toJson(List<UUID> ids) {
        if (ids == null) return "[]";
        try { return objectMapper.writeValueAsString(ids); } catch (Exception e) { return "[]"; }
    }
    private List<UUID> fromJson(String s) {
        if (s == null || s.isBlank()) return List.of();
        try { return objectMapper.readValue(s, new TypeReference<List<UUID>>(){}); } catch (Exception e) { return List.of(); }
    }
}
