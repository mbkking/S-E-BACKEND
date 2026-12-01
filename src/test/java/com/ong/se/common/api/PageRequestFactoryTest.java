// Classe Java PageRequestFactoryTest du backend S&E.
package com.ong.se.common.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.ong.se.common.error.ValidationException;
import com.ong.se.common.web.SortWhitelist;

class PageRequestFactoryTest {

	private final PageRequestFactory factory = new PageRequestFactory();
	private final SortWhitelist whitelist = SortWhitelist.of("createdAt", "name");

	@Test
	void appliesDefaultPageAndSize() {
		Pageable pageable = factory.create(null, null, null, whitelist);
		assertEquals(0, pageable.getPageNumber());
		assertEquals(PageRequestFactory.DEFAULT_SIZE, pageable.getPageSize());
		assertEquals(Sort.Direction.ASC, pageable.getSort().getOrderFor("createdAt").getDirection());
	}

	@Test
	void capsSizeAtMaximum() {
		ValidationException ex = assertThrows(ValidationException.class,
				() -> factory.create(0, PageRequestFactory.MAX_SIZE + 1, null, whitelist));
		assertEquals("size", ex.fieldErrors().get(0).field());
	}

	@Test
	void rejectsNegativePage() {
		assertThrows(ValidationException.class, () -> factory.create(-1, 20, null, whitelist));
	}

	@Test
	void rejectsZeroSize() {
		assertThrows(ValidationException.class, () -> factory.create(0, 0, null, whitelist));
	}

	@Test
	void acceptsMaximumSize() {
		Pageable pageable = factory.create(0, PageRequestFactory.MAX_SIZE, List.of("name,desc"), whitelist);
		assertEquals(PageRequestFactory.MAX_SIZE, pageable.getPageSize());
		assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("name").getDirection());
	}
}
