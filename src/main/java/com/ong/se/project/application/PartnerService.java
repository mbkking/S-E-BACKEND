// Service partenaires et liens projet-partenaire.
package com.ong.se.project.application;
import java.util.List; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.project.api.dto.*;
import com.ong.se.project.domain.*; import com.ong.se.project.infrastructure.*;
@Service
public class PartnerService {
 private static final String NOT_FOUND = "Ressource introuvable.";
 private final PartnerRepository partnerRepository; private final ProjectPartnerRepository projectPartnerRepository; private final ProjectRefRepository projectRepository; private final ScopeGuard scopeGuard;
 public PartnerService(PartnerRepository partnerRepository, ProjectPartnerRepository projectPartnerRepository, ProjectRefRepository projectRepository, ScopeGuard scopeGuard){ this.partnerRepository=partnerRepository; this.projectPartnerRepository=projectPartnerRepository; this.projectRepository=projectRepository; this.scopeGuard=scopeGuard; }
 @Transactional public PartnerView create(PartnerRequest req){ Partner p=new Partner(req.name().trim()); p.setContactEmail(req.contactEmail()); if(req.active()!=null) p.setActive(req.active()); return toView(partnerRepository.save(p)); }
 @Transactional(readOnly=true) public List<PartnerView> list(){ return partnerRepository.findAll().stream().map(this::toView).toList(); }
 @Transactional(readOnly=true) public PartnerView get(UUID id){ return toView(partnerRepository.findById(id).orElseThrow(()->new NotFoundException(NOT_FOUND))); }
 @Transactional public PartnerView update(UUID id, PartnerRequest req){ Partner p=partnerRepository.findById(id).orElseThrow(()->new NotFoundException(NOT_FOUND)); if(req.name()!=null && !req.name().isBlank()) p.setName(req.name().trim()); if(req.contactEmail()!=null) p.setContactEmail(req.contactEmail()); if(req.active()!=null) p.setActive(req.active()); return toView(partnerRepository.save(p)); }
 @Transactional(readOnly=true) public List<ProjectPartnerView> listProjectPartners(AuthenticatedUser actor, UUID projectId){ scopeGuard.requireProject(actor.userId(), projectId); projectRepository.findById(projectId).orElseThrow(()->new NotFoundException(NOT_FOUND)); return projectPartnerRepository.findByProjectIdAndActiveTrue(projectId).stream().map(this::toView).toList(); }
 @Transactional public List<ProjectPartnerView> replaceProjectPartners(AuthenticatedUser actor, UUID projectId, ReplaceProjectPartnersRequest req){ scopeGuard.requireProject(actor.userId(), projectId); ProjectRef project=projectRepository.findById(projectId).orElseThrow(()->new NotFoundException(NOT_FOUND)); List<ProjectPartner> existing=projectPartnerRepository.findByProjectIdAndActiveTrue(projectId); for(ProjectPartner pp: existing){ pp.setActive(false); projectPartnerRepository.save(pp);} if(req!=null && req.partners()!=null){ for(ProjectPartnerRequest item:req.partners()){ upsert(project,item); } } return listProjectPartners(actor, projectId); }
 @Transactional public ProjectPartnerView addProjectPartner(AuthenticatedUser actor, UUID projectId, ProjectPartnerRequest req){ scopeGuard.requireProject(actor.userId(), projectId); ProjectRef project=projectRepository.findById(projectId).orElseThrow(()->new NotFoundException(NOT_FOUND)); return toView(upsert(project,req)); }
 @Transactional public void removeProjectPartner(AuthenticatedUser actor, UUID projectId, UUID partnerId){ scopeGuard.requireProject(actor.userId(), projectId); ProjectPartner pp=projectPartnerRepository.findByProjectIdAndPartnerId(projectId,partnerId).orElseThrow(()->new NotFoundException(NOT_FOUND)); pp.setActive(false); projectPartnerRepository.save(pp); }
 private ProjectPartner upsert(ProjectRef project, ProjectPartnerRequest req){ Partner partner=partnerRepository.findById(req.partnerId()).orElseThrow(()->new NotFoundException(NOT_FOUND)); ProjectPartner pp=projectPartnerRepository.findByProjectIdAndPartnerId(project.getId(), partner.getId()).orElseGet(()->new ProjectPartner(project,partner)); pp.setRole(req.role()); pp.setStartDate(req.startDate()); pp.setEndDate(req.endDate()); pp.setActive(true); return projectPartnerRepository.save(pp); }
 private PartnerView toView(Partner p){ return new PartnerView(p.getId(), p.getName(), p.getContactEmail(), p.isActive()); }
 private ProjectPartnerView toView(ProjectPartner pp){ return new ProjectPartnerView(pp.getId(), pp.getProject().getId(), pp.getPartner().getId(), pp.getPartner().getName(), pp.getRole(), pp.getStartDate(), pp.getEndDate(), pp.isActive()); }
}
