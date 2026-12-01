// Classe Java ZoneScopeTest du backend S&E.
package com.ong.se.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ZoneScopeTest {

	@Test
	void factoriesTargetASingleLevel() {
		UUID id = UUID.randomUUID();

		assertEquals(id, ZoneScope.region(id).regionId());
		assertEquals(id, ZoneScope.department(id).departmentId());
		assertEquals(id, ZoneScope.commune(id).communeId());
		assertEquals(id, ZoneScope.village(id).villageId());
	}

	@Test
	void zeroOrSeveralLevelsAreRejected() {
		UUID id = UUID.randomUUID();

		assertThrows(IllegalArgumentException.class, () -> new ZoneScope(null, null, null, null));
		assertThrows(IllegalArgumentException.class, () -> new ZoneScope(id, id, null, null));
		assertThrows(IllegalArgumentException.class, () -> new ZoneScope(id, id, id, id));
	}
}
