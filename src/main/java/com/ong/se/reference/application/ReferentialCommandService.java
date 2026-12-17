// Service de commande des referentiels geographiques.
package com.ong.se.reference.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.reference.api.dto.CommuneRequest;
import com.ong.se.reference.api.dto.CommuneView;
import com.ong.se.reference.api.dto.CountryRequest;
import com.ong.se.reference.api.dto.CountryView;
import com.ong.se.reference.api.dto.DepartmentRequest;
import com.ong.se.reference.api.dto.DepartmentView;
import com.ong.se.reference.api.dto.RegionRequest;
import com.ong.se.reference.api.dto.RegionView;
import com.ong.se.reference.api.dto.VillageRequest;
import com.ong.se.reference.api.dto.VillageView;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Country;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.CountryRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

@Service
public class ReferentialCommandService {
    private static final String NOT_FOUND = "Ressource introuvable.";
    private final CountryRepository countryRepository;
    private final RegionRepository regionRepository;
    private final DepartmentRepository departmentRepository;
    private final CommuneRepository communeRepository;
    private final VillageRepository villageRepository;

    public ReferentialCommandService(CountryRepository countryRepository, RegionRepository regionRepository, DepartmentRepository departmentRepository, CommuneRepository communeRepository, VillageRepository villageRepository) {
        this.countryRepository = countryRepository;
        this.regionRepository = regionRepository;
        this.departmentRepository = departmentRepository;
        this.communeRepository = communeRepository;
        this.villageRepository = villageRepository;
    }

    @Transactional
    public CountryView createCountry(CountryRequest req) {
        Country c = new Country(req.code().trim(), req.name().trim());
        if (req.active() != null) c.setActive(req.active());
        return CountryView.from(countryRepository.save(c));
    }

    @Transactional
    public CountryView updateCountry(UUID id, CountryRequest req) {
        Country c = countryRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (req.code() != null && !req.code().isBlank()) c.setCode(req.code().trim());
        if (req.name() != null && !req.name().isBlank()) c.setName(req.name().trim());
        if (req.active() != null) c.setActive(req.active());
        return CountryView.from(countryRepository.save(c));
    }

    @Transactional
    public RegionView createRegion(RegionRequest req) {
        Region r = new Region(req.code().trim(), req.name().trim());
        if (req.active() != null) r.setActive(req.active());
        if (req.countryId() != null) r.setCountry(country(req.countryId()));
        return RegionView.from(regionRepository.save(r));
    }

    @Transactional
    public RegionView updateRegion(UUID id, RegionRequest req) {
        Region r = regionRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (req.countryId() != null) r.setCountry(country(req.countryId()));
        if (req.code() != null && !req.code().isBlank()) r.setCode(req.code().trim());
        if (req.name() != null && !req.name().isBlank()) r.setName(req.name().trim());
        if (req.active() != null) r.setActive(req.active());
        return RegionView.from(regionRepository.save(r));
    }

    @Transactional
    public DepartmentView createDepartment(DepartmentRequest req) {
        Region region = regionRepository.findById(req.regionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Department d = new Department(region, req.code().trim(), req.name().trim());
        if (req.active() != null) d.setActive(req.active());
        return DepartmentView.from(departmentRepository.save(d));
    }

    @Transactional
    public DepartmentView updateDepartment(UUID id, DepartmentRequest req) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (req.regionId() != null) d.setRegion(regionRepository.findById(req.regionId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.code() != null && !req.code().isBlank()) d.setCode(req.code().trim());
        if (req.name() != null && !req.name().isBlank()) d.setName(req.name().trim());
        if (req.active() != null) d.setActive(req.active());
        return DepartmentView.from(departmentRepository.save(d));
    }

    @Transactional
    public CommuneView createCommune(CommuneRequest req) {
        Department dep = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Commune c = new Commune(dep, req.code().trim(), req.name().trim());
        if (req.active() != null) c.setActive(req.active());
        return CommuneView.from(communeRepository.save(c));
    }

    @Transactional
    public CommuneView updateCommune(UUID id, CommuneRequest req) {
        Commune c = communeRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (req.departmentId() != null) c.setDepartment(departmentRepository.findById(req.departmentId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.code() != null && !req.code().isBlank()) c.setCode(req.code().trim());
        if (req.name() != null && !req.name().isBlank()) c.setName(req.name().trim());
        if (req.active() != null) c.setActive(req.active());
        return CommuneView.from(communeRepository.save(c));
    }

    @Transactional
    public VillageView createVillage(VillageRequest req) {
        Commune commune = communeRepository.findById(req.communeId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        Village v = new Village(commune, req.code().trim(), req.name().trim());
        if (req.active() != null) v.setActive(req.active());
        return VillageView.from(villageRepository.save(v));
    }

    @Transactional
    public VillageView updateVillage(UUID id, VillageRequest req) {
        Village v = villageRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
        if (req.communeId() != null) v.setCommune(communeRepository.findById(req.communeId()).orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        if (req.code() != null && !req.code().isBlank()) v.setCode(req.code().trim());
        if (req.name() != null && !req.name().isBlank()) v.setName(req.name().trim());
        if (req.active() != null) v.setActive(req.active());
        return VillageView.from(villageRepository.save(v));
    }

    private Country country(UUID id) {
        return countryRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }
}
