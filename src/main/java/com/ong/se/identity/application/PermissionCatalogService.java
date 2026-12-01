package com.ong.se.identity.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.api.dto.PermissionGroup;
import com.ong.se.identity.api.dto.PermissionView;
import com.ong.se.identity.domain.Permission;
import com.ong.se.identity.infrastructure.persistence.PermissionRepository;

/**
 * Catalogue des permissions en lecture seule (E6, U-08) : référentiel seedé par
 * migration (B-07), regroupé par ressource et trié par code. Aucune écriture n'y
 * est possible — les permissions se configurent uniquement par les rôles.
 */
@Service
public class PermissionCatalogService {

	private final PermissionRepository permissionRepository;

	public PermissionCatalogService(PermissionRepository permissionRepository) {
		this.permissionRepository = permissionRepository;
	}

	@Transactional(readOnly = true)
	public List<PermissionGroup> grouped() {
		Map<String, List<PermissionView>> byResource = new TreeMap<>();
		for (Permission permission : permissionRepository.findAllByOrderByCodeAsc()) {
			byResource.computeIfAbsent(permission.getResource(), resource -> new ArrayList<>())
					.add(new PermissionView(permission.getCode(), permission.getResource(), permission.getAction(),
							permission.getDescription()));
		}
		return byResource.entrySet().stream()
				.map(entry -> new PermissionGroup(entry.getKey(), List.copyOf(entry.getValue())))
				.toList();
	}
}
