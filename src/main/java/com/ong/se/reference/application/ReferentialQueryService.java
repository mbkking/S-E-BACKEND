package com.ong.se.reference.application;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.reference.api.dto.CommuneView;
import com.ong.se.reference.api.dto.DepartmentView;
import com.ong.se.reference.api.dto.RegionView;
import com.ong.se.reference.api.dto.VillageView;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

/**
 * Consultation en lecture seule des référentiels géographiques (ADR-0003, B-02).
 * Aucun endpoint d'écriture n'est exposé dans le Module 0.
 */
@Service
@Transactional(readOnly = true)
public class ReferentialQueryService {

	public static final SortWhitelist GEO_SORT_WHITELIST = SortWhitelist.of("code", "name")
			.withDefault("name", org.springframework.data.domain.Sort.Direction.ASC);

	private final RegionRepository regionRepository;

	private final DepartmentRepository departmentRepository;

	private final CommuneRepository communeRepository;

	private final VillageRepository villageRepository;

	public ReferentialQueryService(RegionRepository regionRepository, DepartmentRepository departmentRepository,
			CommuneRepository communeRepository, VillageRepository villageRepository) {
		this.regionRepository = regionRepository;
		this.departmentRepository = departmentRepository;
		this.communeRepository = communeRepository;
		this.villageRepository = villageRepository;
	}

	public Page<RegionView> listRegions(Boolean active, Pageable pageable) {
		Page<Region> page = active == null ? regionRepository.findAll(pageable)
				: regionRepository.findByActive(active, pageable);
		return page.map(RegionView::from);
	}

	public RegionView getRegion(UUID regionId) {
		return RegionView.from(regionRepository.findById(regionId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable.")));
	}

	public Page<DepartmentView> listDepartments(UUID regionId, Boolean active, Pageable pageable) {
		Page<Department> page;
		if (regionId != null && active != null) {
			page = departmentRepository.findByRegionIdAndActive(regionId, active, pageable);
		}
		else if (regionId != null) {
			page = departmentRepository.findByRegionId(regionId, pageable);
		}
		else if (active != null) {
			page = departmentRepository.findByActive(active, pageable);
		}
		else {
			page = departmentRepository.findAll(pageable);
		}
		return page.map(DepartmentView::from);
	}

	public DepartmentView getDepartment(UUID departmentId) {
		return DepartmentView.from(departmentRepository.findById(departmentId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable.")));
	}

	public Page<CommuneView> listCommunes(UUID departmentId, Boolean active, Pageable pageable) {
		Page<Commune> page;
		if (departmentId != null && active != null) {
			page = communeRepository.findByDepartmentIdAndActive(departmentId, active, pageable);
		}
		else if (departmentId != null) {
			page = communeRepository.findByDepartmentId(departmentId, pageable);
		}
		else if (active != null) {
			page = communeRepository.findByActive(active, pageable);
		}
		else {
			page = communeRepository.findAll(pageable);
		}
		return page.map(CommuneView::from);
	}

	public CommuneView getCommune(UUID communeId) {
		return CommuneView.from(communeRepository.findById(communeId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable.")));
	}

	public Page<VillageView> listVillages(UUID communeId, Boolean active, Pageable pageable) {
		Page<Village> page;
		if (communeId != null && active != null) {
			page = villageRepository.findByCommuneIdAndActive(communeId, active, pageable);
		}
		else if (communeId != null) {
			page = villageRepository.findByCommuneId(communeId, pageable);
		}
		else if (active != null) {
			page = villageRepository.findByActive(active, pageable);
		}
		else {
			page = villageRepository.findAll(pageable);
		}
		return page.map(VillageView::from);
	}

	public VillageView getVillage(UUID villageId) {
		return VillageView.from(villageRepository.findById(villageId)
				.orElseThrow(() -> new NotFoundException("Ressource introuvable.")));
	}
}
