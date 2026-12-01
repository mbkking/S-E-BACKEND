// Classe Java SortWhitelistTest du backend S&E.
package com.ong.se.common.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import com.ong.se.common.error.ValidationException;

class SortWhitelistTest {

	private final SortWhitelist whitelist = SortWhitelist.of("createdAt", "name").withDefault("createdAt", Sort.Direction.DESC);

	@Test
	void usesDefaultSortWhenNoParameter() {
		Sort sort = whitelist.resolve(null);
		assertEquals(Sort.Direction.DESC, sort.getOrderFor("createdAt").getDirection());
	}

	@Test
	void acceptsWhitelistedFieldAndDirection() {
		Sort sort = whitelist.resolve(List.of("name,asc"));
		assertEquals(Sort.Direction.ASC, sort.getOrderFor("name").getDirection());
	}

	@Test
	void acceptsSeveralOrders() {
		Sort sort = whitelist.resolve(List.of("name,desc", "createdAt,asc"));
		assertEquals(2, sort.stream().count());
	}

	@Test
	void rejectsUnknownField() {
		ValidationException ex = assertThrows(ValidationException.class,
				() -> whitelist.resolve(List.of("passwordHash,asc")));
		assertEquals("sort", ex.fieldErrors().get(0).field());
	}

	@Test
	void rejectsUnknownDirection() {
		assertThrows(ValidationException.class, () -> whitelist.resolve(List.of("name,sideways")));
	}

	@Test
	void rejectsMalformedParameter() {
		assertThrows(ValidationException.class, () -> whitelist.resolve(List.of("name,asc,extra")));
	}
}
