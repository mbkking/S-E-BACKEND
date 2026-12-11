package com.ong.se.platform.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.application.PasswordPolicy;
import com.ong.se.identity.application.RoleProvisioningService;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.platform.api.dto.*;
import com.ong.se.platform.domain.*;
import com.ong.se.platform.infrastructure.*;

@Service
public class PlatformAdminService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] PWD_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%".toCharArray();

    private final PlatformClientRepository clientRepository;
    private final PlatformLicenseRepository licenseRepository;
    private final PlatformModuleRepository moduleRepository;
    private final PlatformClientModuleRepository clientModuleRepository;
    private final PlatformInvitationRepository invitationRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleAssignmentRepository assignmentRepository;
    private final RoleProvisioningService roleProvisioningService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    public PlatformAdminService(PlatformClientRepository clientRepository, PlatformLicenseRepository licenseRepository,
            PlatformModuleRepository moduleRepository, PlatformClientModuleRepository clientModuleRepository,
            PlatformInvitationRepository invitationRepository, OrganizationRepository organizationRepository,
            UserRepository userRepository, RoleRepository roleRepository, UserRoleAssignmentRepository assignmentRepository,
            RoleProvisioningService roleProvisioningService, PasswordEncoder passwordEncoder, PasswordPolicy passwordPolicy) {
        this.clientRepository = clientRepository;
        this.licenseRepository = licenseRepository;
        this.moduleRepository = moduleRepository;
        this.clientModuleRepository = clientModuleRepository;
        this.invitationRepository = invitationRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.assignmentRepository = assignmentRepository;
        this.roleProvisioningService = roleProvisioningService;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
    }

    // ---------------- Clients / provisioning ----------------
    @Transactional
    public ProvisionClientResponse provisionClient(AuthenticatedUser actor, ProvisionClientRequest req) {
        String code = req.organizationCode().trim().toUpperCase(Locale.ROOT);
        String name = req.organizationName().trim();
        if (organizationRepository.findByCode(code).isPresent()) throw new ConflictException("Code organisation deja existant");
        String adminEmail = normalizeEmail(req.adminEmail());
        if (userRepository.findByEmail(adminEmail).isPresent()) throw new ConflictException("Email deja utilise");

        Organization org = new Organization(code, name);
        org.setActive(true);
        organizationRepository.save(org);

        roleProvisioningService.provisionForOrganization(org);

        PlatformClient client = new PlatformClient(org, name, req.contactEmail(), actor.userId());
        client.setAcronym(trimToNull(req.acronym()));
        client.setOrganizationType(trimToNull(req.organizationType()));
        client.setCountry(trimToNull(req.country()));
        client.setCity(trimToNull(req.city()));
        client.setAddress(trimToNull(req.address()));
        client.setPhone(trimToNull(req.phone()));
        client.setWebsite(trimToNull(req.website()));
        client.setContactName(trimToNull(req.contactName()));
        client.setContactRole(trimToNull(req.contactRole()));
        client.setContactPersonEmail(trimToNull(req.contactPersonEmail()));
        client.setContactPhone(trimToNull(req.contactPhone()));
        client.setNotes(req.notes());
        clientRepository.save(client);

        // default license
        PlatformLicense license = new PlatformLicense(client, req.planCode() == null || req.planCode().isBlank() ? "STANDARD" : req.planCode().trim().toUpperCase(Locale.ROOT));
        license.setStatus("ACTIVE");
        license.setStartsAt(LocalDate.now());
        license.setEndsAt(req.licenseEndsAt());
        license.setMaxUsers(req.maxUsers());
        licenseRepository.save(license);

        // assign all active modules by default
        for (PlatformModule m : moduleRepository.findAll()) {
            if (m.isActive()) clientModuleRepository.save(new PlatformClientModule(client.getId(), m.getId(), true));
        }

        String tempPassword = generateTempPassword();
        passwordPolicy.validate(tempPassword, "password");
        User admin = new User(org, adminEmail, req.adminFirstName().trim(), req.adminLastName().trim(), passwordEncoder.encode(tempPassword));
        admin.setMustChangePassword(true);
        userRepository.save(admin);

        Role adminRole = roleRepository.findByOrganizationIdOrderByCodeAsc(org.getId()).stream()
                .filter(r -> "ADMIN".equalsIgnoreCase(r.getCode())).findFirst().orElse(null);
        if (adminRole != null) {
            assignmentRepository.save(new UserRoleAssignment(admin, adminRole, org, null, null, null, null, null, actor.userId()));
        }

        return new ProvisionClientResponse(toClientView(client), toLicenseView(license),
                admin.getId(), admin.getEmail(), tempPassword);
    }

    @Transactional(readOnly = true)
    public List<PlatformClientView> listClients() {
        return clientRepository.findAll().stream().map(this::toClientView).toList();
    }

    @Transactional(readOnly = true)
    public PlatformClientView getClient(UUID clientId) {
        return toClientView(requireClient(clientId));
    }

    @Transactional
    public PlatformClientView updateClientStatus(UUID clientId, String status) {
        PlatformClient client = requireClient(clientId);
        String s = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("ACTIVE","SUSPENDED","INACTIVE").contains(s)) throw new ValidationException("status", "statut invalide");
        client.setStatus(s);
        client.getOrganization().setActive("ACTIVE".equals(s));
        organizationRepository.save(client.getOrganization());
        clientRepository.save(client);
        return toClientView(client);
    }

    // ---------------- Licenses ----------------
    @Transactional
    public PlatformLicenseView createLicense(UUID clientId, PlatformLicenseRequest req) {
        PlatformClient client = requireClient(clientId);
        PlatformLicense l = new PlatformLicense(client, req.planCode().trim().toUpperCase(Locale.ROOT));
        l.setStatus(normalizeLicenseStatus(req.status()));
        l.setStartsAt(req.startsAt()); l.setEndsAt(req.endsAt()); l.setMaxUsers(req.maxUsers()); l.setNotes(req.notes());
        licenseRepository.save(l);
        return toLicenseView(l);
    }

    @Transactional(readOnly = true)
    public List<PlatformLicenseView> listLicenses(UUID clientId) {
        requireClient(clientId);
        return licenseRepository.findByClientIdOrderByCreatedAtDesc(clientId).stream().map(this::toLicenseView).toList();
    }

    @Transactional
    public PlatformLicenseView updateLicense(UUID licenseId, PlatformLicenseRequest req) {
        PlatformLicense l = licenseRepository.findById(licenseId).orElseThrow(() -> new NotFoundException("Licence introuvable"));
        if (req.planCode() != null && !req.planCode().isBlank()) l.setPlanCode(req.planCode().trim().toUpperCase(Locale.ROOT));
        if (req.status() != null) l.setStatus(normalizeLicenseStatus(req.status()));
        l.setStartsAt(req.startsAt()); l.setEndsAt(req.endsAt()); l.setMaxUsers(req.maxUsers()); l.setNotes(req.notes());
        licenseRepository.save(l);
        return toLicenseView(l);
    }

    // ---------------- Modules ----------------
    @Transactional
    public PlatformModuleView createModule(PlatformModuleRequest req) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (moduleRepository.findByCodeIgnoreCase(code).isPresent()) throw new ConflictException("Code module deja existant");
        PlatformModule m = new PlatformModule(code, req.name().trim(), req.description());
        m.setActive(req.active() == null || req.active());
        moduleRepository.save(m);
        return toModuleView(m);
    }

    @Transactional(readOnly = true)
    public List<PlatformModuleView> listModules() {
        return moduleRepository.findAll().stream().map(this::toModuleView).toList();
    }

    @Transactional
    public PlatformModuleView updateModule(UUID moduleId, PlatformModuleRequest req) {
        PlatformModule m = moduleRepository.findById(moduleId).orElseThrow(() -> new NotFoundException("Module introuvable"));
        if (req.code() != null && !req.code().isBlank()) {
            String code = req.code().trim().toUpperCase(Locale.ROOT);
            moduleRepository.findByCodeIgnoreCase(code).filter(x -> !x.getId().equals(moduleId)).ifPresent(x -> { throw new ConflictException("Code module deja existant"); });
            m.setCode(code);
        }
        if (req.name() != null && !req.name().isBlank()) m.setName(req.name().trim());
        m.setDescription(req.description());
        if (req.active() != null) m.setActive(req.active());
        moduleRepository.save(m);
        return toModuleView(m);
    }

    @Transactional(readOnly = true)
    public List<PlatformClientModuleView> listClientModules(UUID clientId) {
        requireClient(clientId);
        return clientModuleRepository.findByClientId(clientId).stream().map(this::toClientModuleView).toList();
    }

    @Transactional
    public PlatformClientModuleView setClientModule(UUID clientId, UUID moduleId, boolean enabled) {
        requireClient(clientId);
        moduleRepository.findById(moduleId).orElseThrow(() -> new NotFoundException("Module introuvable"));
        PlatformClientModule cm = clientModuleRepository.findById(new PlatformClientModule.Pk(clientId, moduleId))
                .orElse(new PlatformClientModule(clientId, moduleId, enabled));
        cm.setEnabled(enabled);
        clientModuleRepository.save(cm);
        return toClientModuleView(cm);
    }

    // ---------------- Platform team ----------------
    @Transactional
    public PlatformTeamUserView createPlatformUser(AuthenticatedUser actor, PlatformTeamUserRequest req) {
        Organization platformOrg = organizationRepository.findByCode("BINOV_PLATFORM").orElseThrow(() -> new NotFoundException("Organisation plateforme introuvable"));
        String email = normalizeEmail(req.email());
        if (userRepository.findByEmail(email).isPresent()) throw new ConflictException("Email deja utilise");
        String tempPassword = generateTempPassword();
        passwordPolicy.validate(tempPassword, "password");
        User user = new User(platformOrg, email, req.firstName().trim(), req.lastName().trim(), passwordEncoder.encode(tempPassword));
        user.setMustChangePassword(true);
        userRepository.save(user);
        Role role = roleRepository.findByOrganizationIdOrderByCodeAsc(platformOrg.getId()).stream()
                .filter(r -> "PLATFORM_ADMIN".equalsIgnoreCase(r.getCode())).findFirst()
                .orElseThrow(() -> new NotFoundException("Role plateforme introuvable"));
        assignmentRepository.save(new UserRoleAssignment(user, role, platformOrg, null, null, null, null, null, actor.userId()));
        return new PlatformTeamUserView(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), "PLATFORM_ADMIN", true, tempPassword);
    }

    @Transactional(readOnly = true)
    public List<PlatformTeamUserView> listPlatformUsers() {
        Organization platformOrg = organizationRepository.findByCode("BINOV_PLATFORM").orElseThrow(() -> new NotFoundException("Organisation plateforme introuvable"));
        return userRepository.findByOrganizationId(platformOrg.getId()).stream()
                .map(u -> new PlatformTeamUserView(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), "PLATFORM_ADMIN", u.isActive(), null))
                .toList();
    }

    // ---------------- Platform invitations ----------------
    @Transactional
    public PlatformInvitationView createInvitation(AuthenticatedUser actor, PlatformInvitationRequest req) {
        String email = normalizeEmail(req.email());
        int hours = req.expiresInHours() == null ? 72 : req.expiresInHours();
        if (hours < 1 || hours > 720) throw new ValidationException("expiresInHours", "doit etre entre 1 et 720");
        String rawToken = UUID.randomUUID() + "-" + UUID.randomUUID();
        PlatformInvitation inv = new PlatformInvitation(email, hash(rawToken), Instant.now().plus(hours, ChronoUnit.HOURS), actor.userId());
        inv.setNote(req.note());
        invitationRepository.save(inv);
        return toInvitationView(inv, rawToken);
    }

    @Transactional(readOnly = true)
    public List<PlatformInvitationView> listInvitations() {
        return invitationRepository.findAll().stream().map(i -> toInvitationView(i, null)).toList();
    }

    @Transactional
    public PlatformInvitationView revokeInvitation(UUID invitationId) {
        PlatformInvitation inv = invitationRepository.findById(invitationId).orElseThrow(() -> new NotFoundException("Invitation introuvable"));
        if ("ACCEPTED".equals(inv.getStatus())) throw new ConflictException("Invitation deja acceptee");
        inv.setStatus("REVOKED"); inv.setRevokedAt(Instant.now()); invitationRepository.save(inv);
        return toInvitationView(inv, null);
    }

    @Transactional
    public PlatformInvitationView acceptInvitation(AuthenticatedUser actor, PlatformInvitationAcceptRequest req) {
        User user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException("Utilisateur introuvable"));
        PlatformInvitation inv = invitationRepository.findByTokenHash(hash(req.token().trim())).orElseThrow(() -> new NotFoundException("Invitation introuvable"));
        if (!"PENDING".equals(inv.getStatus())) throw new ConflictException("Invitation non active");
        if (inv.getExpiresAt().isBefore(Instant.now())) { inv.setStatus("EXPIRED"); invitationRepository.save(inv); throw new ConflictException("Invitation expiree"); }
        if (!normalizeEmail(user.getEmail()).equals(normalizeEmail(inv.getEmail()))) throw new com.ong.se.common.error.ForbiddenException("Cette invitation ne correspond pas a votre compte");
        Organization platformOrg = organizationRepository.findByCode("BINOV_PLATFORM").orElseThrow(() -> new NotFoundException("Organisation plateforme introuvable"));
        if (user.getOrganization() == null || !user.getOrganization().getId().equals(platformOrg.getId())) throw new com.ong.se.common.error.ForbiddenException("Invitation plateforme reservee aux comptes plateforme");
        Role role = roleRepository.findByOrganizationIdOrderByCodeAsc(platformOrg.getId()).stream()
                .filter(r -> "PLATFORM_ADMIN".equalsIgnoreCase(r.getCode())).findFirst()
                .orElseThrow(() -> new NotFoundException("Role plateforme introuvable"));
        boolean already = assignmentRepository.findByUserId(user.getId()).stream().anyMatch(a -> a.getRole()!=null && a.getRole().getId().equals(role.getId()));
        if (!already) assignmentRepository.save(new UserRoleAssignment(user, role, platformOrg, null, null, null, null, null, inv.getInvitedByUserId()));
        inv.setStatus("ACCEPTED"); inv.setAcceptedAt(Instant.now()); inv.setAcceptedByUserId(user.getId()); invitationRepository.save(inv);
        return toInvitationView(inv, null);
    }

    // ---------------- helpers ----------------
    private PlatformClient requireClient(UUID id) { return clientRepository.findById(id).orElseThrow(() -> new NotFoundException("Client introuvable")); }

    private String normalizeEmail(String email){ if(email==null||email.isBlank()) throw new ValidationException("email","email requis"); return email.trim().toLowerCase(Locale.ROOT); }
    private String trimToNull(String v){ return v==null||v.isBlank()?null:v.trim(); }

    private String normalizeLicenseStatus(String status){ String s = status==null?"ACTIVE":status.trim().toUpperCase(Locale.ROOT); if(!List.of("ACTIVE","SUSPENDED","EXPIRED").contains(s)) throw new ValidationException("status","statut invalide"); return s; }

    private String generateTempPassword() { char[] c=new char[20]; for(int i=0;i<c.length;i++) c[i]=PWD_ALPHABET[RANDOM.nextInt(PWD_ALPHABET.length)]; return new String(c); }

    private String hash(String raw){ try { MessageDigest md=MessageDigest.getInstance("SHA-256"); return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8))); } catch(Exception e){ throw new IllegalStateException(e);} }

    private PlatformClientView toClientView(PlatformClient c){ return new PlatformClientView(c.getId(), c.getOrganization().getId(), c.getOrganization().getCode(), c.getDisplayName(), c.getAcronym(), c.getOrganizationType(), c.getCountry(), c.getCity(), c.getAddress(), c.getContactEmail(), c.getPhone(), c.getWebsite(), c.getContactName(), c.getContactRole(), c.getContactPersonEmail(), c.getContactPhone(), c.getStatus(), c.getProvisionedAt()); }
    private PlatformLicenseView toLicenseView(PlatformLicense l){ return new PlatformLicenseView(l.getId(), l.getClient().getId(), l.getPlanCode(), l.getStatus(), l.getStartsAt(), l.getEndsAt(), l.getMaxUsers(), l.getNotes()); }
    private PlatformModuleView toModuleView(PlatformModule m){ return new PlatformModuleView(m.getId(), m.getCode(), m.getName(), m.getDescription(), m.isActive()); }
    private PlatformClientModuleView toClientModuleView(PlatformClientModule cm){ return new PlatformClientModuleView(cm.getClientId(), cm.getModuleId(), cm.isEnabled()); }
    private PlatformInvitationView toInvitationView(PlatformInvitation i, String token){ return new PlatformInvitationView(i.getId(), i.getEmail(), i.getStatus(), i.getExpiresAt(), i.getCreatedAt(), i.getAcceptedAt(), i.getRevokedAt(), i.getNote(), token); }
}
