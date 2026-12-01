// Classe Java ZoneScope du backend S&E.
package com.ong.se.common.security;

import java.util.UUID;

public record ZoneScope(UUID regionId, UUID departmentId, UUID communeId, UUID villageId) {

	public ZoneScope {
		long levels = countNonNull(regionId, departmentId, communeId, villageId);
		if (levels != 1) {
			throw new IllegalArgumentException("Une cible de périmètre zone doit porter exactement un niveau.");
		}
	}

	public static ZoneScope region(UUID regionId) {
		return new ZoneScope(regionId, null, null, null);
	}

	public static ZoneScope department(UUID departmentId) {
		return new ZoneScope(null, departmentId, null, null);
	}

	public static ZoneScope commune(UUID communeId) {
		return new ZoneScope(null, null, communeId, null);
	}

	public static ZoneScope village(UUID villageId) {
		return new ZoneScope(null, null, null, villageId);
	}

	private static long countNonNull(UUID... ids) {
		long count = 0;
		for (UUID id : ids) {
			if (id != null) {
				count++;
			}
		}
		return count;
	}
}
