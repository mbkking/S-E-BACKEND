// Service applicatif M3 : indicateurs, cibles, desagregations, realisations, performance.
package com.ong.se.indicator.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.*; import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.domain.User; import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository; import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.indicator.api.dto.*;
import com.ong.se.indicator.domain.*;
import com.ong.se.indicator.infrastructure.*;
import com.ong.se.project.domain.ProjectRef; import com.ong.se.project.infrastructure.ProjectRefRepository;

@Service
public class IndicatorService {
 public static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code","title","createdAt","level").withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC);
 private static final String NOT_FOUND = "Ressource introuvable.";
 private final IndicatorRepository indicatorRepository; private final IndicatorTargetRepository targetRepository;
 private final IndicatorDisaggregationRepository disaggregationRepository; private final IndicatorRealisationRepository realisationRepository;
 private final ProjectRefRepository projectRepository; private final UserRepository userRepository; private final UserRoleAssignmentRepository assignmentRepository;
 private final ScopeGuard scopeGuard; private final AuditService auditService;

 public IndicatorService(IndicatorRepository indicatorRepository, IndicatorTargetRepository targetRepository, IndicatorDisaggregationRepository disaggregationRepository, IndicatorRealisationRepository realisationRepository, ProjectRefRepository projectRepository, UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository, ScopeGuard scopeGuard, AuditService auditService){
  this.indicatorRepository=indicatorRepository; this.targetRepository=targetRepository; this.disaggregationRepository=disaggregationRepository; this.realisationRepository=realisationRepository;
  this.projectRepository=projectRepository; this.userRepository=userRepository; this.assignmentRepository=assignmentRepository; this.scopeGuard=scopeGuard; this.auditService=auditService;
 }

 @Transactional(readOnly=true)
 public Page<IndicatorListItem> list(AuthenticatedUser actor, String q, String level, UUID projectId, String unit, Pageable pageable){
  // Perimetre projet : une affectation limitee a un projet ne doit pas exposer les indicateurs des autres projets (aligne sur ScopeGuard.requireProject).
  Set<UUID> orgWide = new LinkedHashSet<>(); Set<UUID> scopedProjects = new LinkedHashSet<>();
  for (UserRoleAssignment a : assignmentRepository.findByUserId(actor.userId())){
   if (a.getProject()!=null) scopedProjects.add(a.getProject().getId());
   else if (a.getOrganization()!=null) orgWide.add(a.getOrganization().getId());
  }
  if (orgWide.isEmpty() && scopedProjects.isEmpty()) return Page.empty(pageable);
  Specification<Indicator> spec = (root,query,cb)->{
   List<jakarta.persistence.criteria.Predicate> parts = new ArrayList<>();
   if (!orgWide.isEmpty()) parts.add(root.get("project").get("organization").get("id").in(orgWide));
   if (!scopedProjects.isEmpty()) parts.add(root.get("project").get("id").in(scopedProjects));
   return cb.or(parts.toArray(new jakarta.persistence.criteria.Predicate[0]));
  };
  if (projectId!=null){ scopeGuard.requireProject(actor.userId(), projectId); spec = spec.and((root,query,cb)->cb.equal(root.get("project").get("id"), projectId)); }
  if (q!=null && !q.isBlank()){ String p="%"+q.trim().toLowerCase(Locale.ROOT)+"%"; spec=spec.and((root,query,cb)->cb.or(cb.like(cb.lower(root.get("code")),p), cb.like(cb.lower(root.get("title")),p))); }
  if (level!=null && !level.isBlank()) spec=spec.and((root,query,cb)->cb.equal(cb.lower(root.get("level")), level.trim().toLowerCase(Locale.ROOT)));
  if (unit!=null && !unit.isBlank()) spec=spec.and((root,query,cb)->cb.equal(cb.lower(root.get("unit")), unit.trim().toLowerCase(Locale.ROOT)));
  return indicatorRepository.findAll(spec,pageable).map(this::toListItem);
 }

 @Transactional
 public IndicatorView create(AuthenticatedUser actor, CreateIndicatorRequest r, String ip, String ua){
  ProjectRef project = requireProject(actor, r.projectId());
  if (indicatorRepository.findByProjectIdAndCode(project.getId(), r.code().trim()).isPresent()) throw new ConflictException("Un indicateur existe déjà avec ce code pour ce projet.");
  Indicator i = new Indicator(project, r.code().trim(), r.title().trim());
  apply(i,r.definition(),r.level(),r.unit(),r.baseline(),r.frequency(),r.direction(),r.calculationMethod(),r.source());
  indicatorRepository.save(i); audit(actor,"INDICATOR_CREATED",i.getId(),ip,ua); return toView(i);
 }

 @Transactional(readOnly=true)
 public IndicatorView get(AuthenticatedUser actor, UUID indicatorId){ return toView(requireIndicator(actor, indicatorId)); }

 @Transactional
 public IndicatorView update(AuthenticatedUser actor, UUID indicatorId, UpdateIndicatorRequest r, String ip, String ua){
  Indicator i = requireIndicator(actor, indicatorId);
  if (r.code()!=null){ String code=r.code().trim(); if(code.isBlank()) throw new ValidationException("code","ne peut pas être vide");
    indicatorRepository.findByProjectIdAndCode(i.getProject().getId(), code).filter(o->!o.getId().equals(i.getId())).ifPresent(o->{throw new ConflictException("Code indicateur déjà utilisé.");}); i.setCode(code); }
  if (r.title()!=null) i.setTitle(requireNonBlank(r.title(),"title"));
  if (r.definition()!=null) i.setDefinition(trimToNull(r.definition()));
  if (r.level()!=null) i.setLevel(trimToNull(r.level()));
  if (r.unit()!=null) i.setUnit(trimToNull(r.unit()));
  if (r.baseline()!=null) i.setBaseline(r.baseline());
  if (r.frequency()!=null) i.setFrequency(trimToNull(r.frequency()));
  if (r.direction()!=null && !r.direction().isBlank()) i.setDirection(parseDirection(r.direction()));
  if (r.calculationMethod()!=null) i.setCalculationMethod(requireNonBlank(r.calculationMethod(),"calculationMethod"));
  if (r.source()!=null) i.setSource(trimToNull(r.source()));
  if (r.active()!=null) i.setActive(r.active());
  indicatorRepository.save(i); audit(actor,"INDICATOR_UPDATED",i.getId(),ip,ua); return toView(i);
 }

 @Transactional(readOnly=true)
 public List<TargetView> listTargets(AuthenticatedUser actor, UUID indicatorId){ requireIndicator(actor, indicatorId); return targetRepository.findByIndicatorIdOrderByPeriodStartAsc(indicatorId).stream().map(this::toTargetView).toList(); }

 @Transactional
 public TargetView createTarget(AuthenticatedUser actor, UUID indicatorId, CreateTargetRequest r, String ip, String ua){
  Indicator i = requireIndicator(actor, indicatorId);
  if (r.periodEnd().isBefore(r.periodStart())) throw new ValidationException("periodEnd","doit être >= periodStart");
  for (IndicatorTarget t : targetRepository.findByIndicatorIdOrderByPeriodStartAsc(indicatorId)) {
   if (t.isActive() && t.getPeriodType().equalsIgnoreCase(r.periodType().trim()) && overlaps(t.getPeriodStart(),t.getPeriodEnd(),r.periodStart(),r.periodEnd()))
    throw new ConflictException("Chevauchement de période cible pour cette granularité.");
  }
  IndicatorTarget t = new IndicatorTarget(i, r.periodType().trim(), r.periodStart(), r.periodEnd(), r.targetValue());
  targetRepository.save(t); audit(actor,"INDICATOR_TARGET_CREATED",i.getId(),ip,ua); return toTargetView(t);
 }

 @Transactional
 public TargetView updateTarget(AuthenticatedUser actor, UUID targetId, CreateTargetRequest r, String ip, String ua){
  IndicatorTarget t = targetRepository.findById(targetId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  Indicator i = requireIndicator(actor, t.getIndicator().getId());
  if (r.periodEnd().isBefore(r.periodStart())) throw new ValidationException("periodEnd","doit être >= periodStart");
  t.setPeriodType(r.periodType().trim()); t.setPeriodStart(r.periodStart()); t.setPeriodEnd(r.periodEnd()); t.setTargetValue(r.targetValue());
  targetRepository.save(t); audit(actor,"INDICATOR_TARGET_UPDATED",i.getId(),ip,ua); return toTargetView(t);
 }

 @Transactional
 public void deactivateTarget(AuthenticatedUser actor, UUID targetId, String ip, String ua){
  IndicatorTarget t = targetRepository.findById(targetId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  Indicator i = requireIndicator(actor, t.getIndicator().getId());
  t.setActive(false); targetRepository.save(t); audit(actor,"INDICATOR_TARGET_DEACTIVATED",i.getId(),ip,ua);
 }

 @Transactional(readOnly=true)
 public List<DisaggregationView> listDisaggregations(AuthenticatedUser actor, UUID indicatorId){ requireIndicator(actor, indicatorId); return disaggregationRepository.findByIndicatorId(indicatorId).stream().map(d->new DisaggregationView(d.getId(), d.getIndicator().getId(), d.getDimension(), d.getValuesJson())).toList(); }

 @Transactional
 public DisaggregationView addDisaggregation(AuthenticatedUser actor, UUID indicatorId, CreateDisaggregationRequest r, String ip, String ua){
  Indicator i = requireIndicator(actor, indicatorId);
  IndicatorDisaggregation d = new IndicatorDisaggregation(i, requireNonBlank(r.dimension(),"dimension")); d.setValuesJson(trimToNull(r.valuesJson()));
  disaggregationRepository.save(d); audit(actor,"INDICATOR_DISAGGREGATION_ADDED",i.getId(),ip,ua); return new DisaggregationView(d.getId(), i.getId(), d.getDimension(), d.getValuesJson());
 }

 @Transactional
 public RealisationView createRealisation(AuthenticatedUser actor, UUID indicatorId, CreateRealisationRequest r, String ip, String ua){
  Indicator i = requireIndicator(actor, indicatorId);
  if (r.value()==null) throw new ValidationException("value","requis");
  IndicatorRealisation real = new IndicatorRealisation(i, r.value());
  real.setPeriodStart(r.periodStart()); real.setPeriodEnd(r.periodEnd()); real.setSource(trimToNull(r.source())); real.setZoneLabel(trimToNull(r.zoneLabel()));
  real.setSubmittedBy(requireActor(actor)); real.setStatus(IndicatorRealisationStatus.SUBMITTED);
  realisationRepository.save(real); audit(actor,"INDICATOR_REALISATION_CREATED",i.getId(),ip,ua); return toRealisationView(real);
 }

 @Transactional(readOnly=true)
 public Page<RealisationView> listRealisations(AuthenticatedUser actor, UUID indicatorId, Pageable pageable){ requireIndicator(actor, indicatorId); return realisationRepository.findByIndicatorId(indicatorId, pageable).map(this::toRealisationView); }

 @Transactional(readOnly=true)
 public RealisationView getRealisation(AuthenticatedUser actor, UUID realisationId){ IndicatorRealisation r = realisationRepository.findById(realisationId).orElseThrow(() -> new NotFoundException(NOT_FOUND)); requireIndicator(actor, r.getIndicator().getId()); return toRealisationView(r); }

 @Transactional
 public RealisationView validateRealisation(AuthenticatedUser actor, UUID realisationId, String ip, String ua){
  IndicatorRealisation r = realisationRepository.findById(realisationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  requireIndicator(actor, r.getIndicator().getId());
  r.setStatus(IndicatorRealisationStatus.VALIDATED); r.setValidatedBy(requireActor(actor)); r.setRejectionReason(null);
  realisationRepository.save(r); audit(actor,"INDICATOR_REALISATION_VALIDATED",r.getIndicator().getId(),ip,ua); return toRealisationView(r);
 }

 @Transactional
 public RealisationView rejectRealisation(AuthenticatedUser actor, UUID realisationId, RejectRealisationRequest req, String ip, String ua){
  IndicatorRealisation r = realisationRepository.findById(realisationId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
  requireIndicator(actor, r.getIndicator().getId());
  if (req==null || req.reason()==null || req.reason().isBlank()) throw new ValidationException("reason","motif requis");
  r.setStatus(IndicatorRealisationStatus.REJECTED); r.setValidatedBy(requireActor(actor)); r.setRejectionReason(req.reason().trim());
  realisationRepository.save(r); audit(actor,"INDICATOR_REALISATION_REJECTED",r.getIndicator().getId(),ip,ua); return toRealisationView(r);
 }

 @Transactional(readOnly=true)
 public PerformanceView performance(AuthenticatedUser actor, UUID indicatorId, LocalDate periodStart, LocalDate periodEnd){
  Indicator i = requireIndicator(actor, indicatorId);
  List<IndicatorRealisation> validated = realisationRepository.findByIndicatorIdAndStatus(indicatorId, IndicatorRealisationStatus.VALIDATED);
  BigDecimal realised = validated.stream().filter(r->matchesPeriod(r,periodStart,periodEnd)).map(IndicatorRealisation::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
  IndicatorTarget target = targetRepository.findByIndicatorIdOrderByPeriodStartAsc(indicatorId).stream().filter(IndicatorTarget::isActive).filter(t->matchesTarget(t,periodStart,periodEnd)).findFirst().orElse(null);
  BigDecimal targetValue = target==null?null:target.getTargetValue();
  BigDecimal rate = null; String status="N/A";
  if (targetValue!=null && targetValue.compareTo(BigDecimal.ZERO)!=0){ rate = realised.multiply(BigDecimal.valueOf(100)).divide(targetValue,2,RoundingMode.HALF_UP); status="CALCULATED"; }
  BigDecimal gap = targetValue==null?null:realised.subtract(targetValue);
  String period = (periodStart==null?"":"") + (periodStart!=null?periodStart.toString():"") + (periodEnd!=null?"/"+periodEnd:"");
  return new PerformanceView(i.getId(), period.isBlank()?null:period, realised, targetValue, rate, gap, status);
 }

 @Transactional
 public PerformanceView recalculate(AuthenticatedUser actor, UUID indicatorId, LocalDate periodStart, LocalDate periodEnd, String ip, String ua){
  PerformanceView p = performance(actor, indicatorId, periodStart, periodEnd); audit(actor,"INDICATOR_RECALCULATED",indicatorId,ip,ua); return p;
 }

 @Transactional(readOnly=true)
 public List<Map<String,Object>> history(AuthenticatedUser actor, UUID indicatorId){
  requireIndicator(actor, indicatorId);
  List<IndicatorRealisation> all = realisationRepository.findByIndicatorId(indicatorId, Pageable.unpaged()).getContent();
  List<Map<String,Object>> out = new ArrayList<>();
  for (IndicatorRealisation r : all){ Map<String,Object> m=new LinkedHashMap<>(); m.put("realisationId",r.getId()); m.put("status",r.getStatus().name()); m.put("value",r.getValue()); m.put("periodStart",r.getPeriodStart()); m.put("periodEnd",r.getPeriodEnd()); m.put("createdAt",r.getCreatedAt()); out.add(m); }
  return out;
 }

 private Indicator requireIndicator(AuthenticatedUser actor, UUID id){ Indicator i = indicatorRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND)); scopeGuard.requireProject(actor.userId(), i.getProject().getId()); return i; }
 private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId){ scopeGuard.requireProject(actor.userId(), projectId); return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND)); }
 private User requireActor(AuthenticatedUser actor){ return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)); }
 private void audit(AuthenticatedUser actor, String action, UUID entityId, String ip, String ua){ auditService.record(AuditService.ACTOR_USER, actor.userId(), action, AuditService.OUTCOME_SUCCESS, null, "INDICATOR", entityId.toString(), null, null, ip, ua); }
 private IndicatorListItem toListItem(Indicator i){ return new IndicatorListItem(i.getId(), i.getProject().getId(), i.getCode(), i.getTitle(), i.getLevel(), i.getUnit(), i.getFrequency(), i.isActive()); }
 private IndicatorView toView(Indicator i){ return new IndicatorView(i.getId(), i.getProject().getId(), i.getCode(), i.getTitle(), i.getDefinition(), i.getLevel(), i.getUnit(), i.getBaseline(), i.getFrequency(), i.getDirection().name(), i.getCalculationMethod(), i.getSource(), i.isActive(), i.getCreatedAt(), i.getUpdatedAt(), i.getVersion()); }
 private TargetView toTargetView(IndicatorTarget t){ return new TargetView(t.getId(), t.getIndicator().getId(), t.getPeriodType(), t.getPeriodStart(), t.getPeriodEnd(), t.getTargetValue(), t.isActive()); }
 private RealisationView toRealisationView(IndicatorRealisation r){ return new RealisationView(r.getId(), r.getIndicator().getId(), r.getValue(), r.getPeriodStart(), r.getPeriodEnd(), r.getStatus().name(), r.getSource(), r.isManual(), r.getZoneLabel(), r.getSubmittedBy()==null?null:r.getSubmittedBy().getId(), r.getValidatedBy()==null?null:r.getValidatedBy().getId(), r.getRejectionReason(), r.getCreatedAt()); }
 private void apply(Indicator i,String definition,String level,String unit,BigDecimal baseline,String frequency,String direction,String calc,String source){ i.setDefinition(trimToNull(definition)); i.setLevel(trimToNull(level)); i.setUnit(trimToNull(unit)); i.setBaseline(baseline); i.setFrequency(trimToNull(frequency)); if(direction!=null && !direction.isBlank()) i.setDirection(parseDirection(direction)); if(calc!=null && !calc.isBlank()) i.setCalculationMethod(calc.trim()); i.setSource(trimToNull(source)); }
 private static IndicatorDirection parseDirection(String v){ try { return IndicatorDirection.valueOf(v.trim().toUpperCase(Locale.ROOT)); } catch(Exception e){ throw new ValidationException("direction","INCREASE ou DECREASE attendu"); } }
 private static boolean overlaps(LocalDate a1,LocalDate a2,LocalDate b1,LocalDate b2){ return !a2.isBefore(b1) && !b2.isBefore(a1); }
 private static boolean matchesPeriod(IndicatorRealisation r, LocalDate start, LocalDate end){ if(start==null && end==null) return true; if(r.getPeriodStart()==null||r.getPeriodEnd()==null) return false; return (start==null || !r.getPeriodEnd().isBefore(start)) && (end==null || !r.getPeriodStart().isAfter(end)); }
 private static boolean matchesTarget(IndicatorTarget t, LocalDate start, LocalDate end){ if(start==null && end==null) return true; return (start==null || !t.getPeriodEnd().isBefore(start)) && (end==null || !t.getPeriodStart().isAfter(end)); }
 private static String requireNonBlank(String v,String f){ if(v==null||v.isBlank()) throw new ValidationException(f,"ne peut pas être vide"); return v.trim(); }
 private static String trimToNull(String v){ return v==null||v.isBlank()?null:v.trim(); }
}
