// Service applicatif des demandes d effacement/anonymisation (A1.7 MVP).
package com.ong.se.beneficiary.application;
import java.time.Instant; import java.util.List; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode; import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.beneficiary.api.dto.ErasureRequestCreate; import com.ong.se.beneficiary.api.dto.ErasureRequestView;
import com.ong.se.beneficiary.domain.ErasureRequest; import com.ong.se.beneficiary.infrastructure.BeneficiaryRepository; import com.ong.se.beneficiary.infrastructure.ErasureRequestRepository; import com.ong.se.beneficiary.infrastructure.HouseholdRepository;
@Service
public class ErasureService {
    private final ErasureRequestRepository repository; private final BeneficiaryRepository beneficiaryRepository; private final HouseholdRepository householdRepository; private final UserRepository userRepository; private final AuditService auditService;
    public ErasureService(ErasureRequestRepository repository, BeneficiaryRepository beneficiaryRepository, HouseholdRepository householdRepository, UserRepository userRepository, AuditService auditService) { this.repository = repository; this.beneficiaryRepository = beneficiaryRepository; this.householdRepository = householdRepository; this.userRepository = userRepository; this.auditService = auditService; }
    @Transactional(readOnly = true)
    public List<ErasureRequestView> list() { return repository.findAll().stream().map(this::toView).toList(); }
    @Transactional
    public ErasureRequestView create(AuthenticatedUser actor, ErasureRequestCreate req, String ip, String ua) {
        if (req.subjectType() == null || req.subjectId() == null) throw new ApiException(ErrorCode.BAD_REQUEST, "Sujet effacement invalide");
        String type = req.subjectType().trim().toUpperCase();
        if (!"BENEFICIARY".equals(type) && !"HOUSEHOLD".equals(type)) throw new ApiException(ErrorCode.BAD_REQUEST, "Type sujet non supporte");
        var user = userRepository.findById(actor.userId()).orElse(null);
        ErasureRequest er = repository.save(new ErasureRequest(type, req.subjectId(), req.reason(), user));
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "ERASURE_REQUESTED", AuditService.OUTCOME_SUCCESS, null, "ErasureRequest", er.getId().toString(), ip, ua);
        return toView(er);
    }
    @Transactional
    public ErasureRequestView approve(AuthenticatedUser actor, UUID id, String ip, String ua) {
        ErasureRequest er = repository.findById(id).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!"PENDING".equals(er.getStatus())) throw new ApiException(ErrorCode.CONFLICT, "Demande non approuvable");
        er.setStatus("APPROVED"); er.setApprovedBy(userRepository.findById(actor.userId()).orElse(null)); er.setApprovedAt(Instant.now());
        repository.save(er);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "ERASURE_APPROVED", AuditService.OUTCOME_SUCCESS, null, "ErasureRequest", er.getId().toString(), ip, ua);
        return toView(er);
    }
    @Transactional
    public ErasureRequestView execute(AuthenticatedUser actor, UUID id, String ip, String ua) {
        ErasureRequest er = repository.findById(id).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!"APPROVED".equals(er.getStatus())) throw new ApiException(ErrorCode.CONFLICT, "Demande non executable");
        String note = anonymize(er.getSubjectType(), er.getSubjectId());
        er.setStatus("EXECUTED"); er.setExecutedBy(userRepository.findById(actor.userId()).orElse(null)); er.setExecutedAt(Instant.now()); er.setResultNote(note);
        repository.save(er);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "ERASURE_EXECUTED", AuditService.OUTCOME_SUCCESS, null, "ErasureRequest", er.getId().toString(), ip, ua);
        return toView(er);
    }
    private String anonymize(String type, UUID subjectId) {
        if ("BENEFICIARY".equals(type)) {
            var b = beneficiaryRepository.findById(subjectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
            b.setFullName("ANONYMIZED-" + shortId(subjectId)); b.setPhone(null); b.setNationalIdRef(null); b.setGender(null);
            b.setBirthDate(null); b.setAgeYears(null); b.setVulnerabilityCategory(null); b.setVulnerabilityNotes(null);
            beneficiaryRepository.save(b);
            return "Beneficiaire anonymise";
        }
        if ("HOUSEHOLD".equals(type)) {
            var h = householdRepository.findById(subjectId).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
            h.setHeadName("ANONYMIZED-" + shortId(subjectId)); h.setHouseholdCode("ANON-" + shortId(subjectId));
            h.setNotes(null); h.setHeadBeneficiary(null);
            householdRepository.save(h);
            return "Menage anonymise";
        }
        throw new ApiException(ErrorCode.BAD_REQUEST, "Type sujet non supporte");
    }
    private static String shortId(UUID id) { return id.toString().substring(0, 8); }
    private ErasureRequestView toView(ErasureRequest e) {
        return new ErasureRequestView(e.getId(), e.getSubjectType(), e.getSubjectId(), e.getReason(), e.getStatus(), e.getRequestedBy()==null?null:e.getRequestedBy().getId(), e.getRequestedAt(), e.getApprovedBy()==null?null:e.getApprovedBy().getId(), e.getApprovedAt(), e.getExecutedBy()==null?null:e.getExecutedBy().getId(), e.getExecutedAt(), e.getResultNote());
    }
}
