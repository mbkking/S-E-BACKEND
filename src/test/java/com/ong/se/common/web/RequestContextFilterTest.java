// Classe Java RequestContextFilterTest du backend S&E.
package com.ong.se.common.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestContextFilterTest {

	private final RequestContextFilter filter = new RequestContextFilter();

	@Test
	void generatesRequestIdAndKeepsSafeCorrelationId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
		request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "appel-123");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<RequestContext.Context> seen = new AtomicReference<>();

		filter.doFilter(request, response, (req, res) -> seen.set(RequestContext.current()));

		assertNotNull(seen.get().requestId());
		assertEquals("appel-123", seen.get().correlationId());
		assertEquals(seen.get().requestId(), response.getHeader(RequestContextFilter.REQUEST_ID_HEADER));
		assertEquals("appel-123", response.getHeader(RequestContextFilter.CORRELATION_ID_HEADER));
	}

	@Test
	void replacesUnsafeCorrelationId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
		request.addHeader(RequestContextFilter.CORRELATION_ID_HEADER, "valeur avec espaces\ninjection");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<RequestContext.Context> seen = new AtomicReference<>();

		filter.doFilter(request, response, (req, res) -> seen.set(RequestContext.current()));

		assertNotEquals("valeur avec espaces\ninjection", seen.get().correlationId());
		assertNotNull(seen.get().correlationId());
	}

	@Test
	void clearsContextAfterRequest() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, (req, res) -> assertNotNull(RequestContext.requestId()));

		assertNull(RequestContext.requestId());
		assertNull(RequestContext.correlationId());
	}

	@Test
	void generatesDifferentRequestIdsForEachRequest() throws Exception {
		MockHttpServletResponse first = new MockHttpServletResponse();
		MockHttpServletResponse second = new MockHttpServletResponse();

		filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/health"), first, (req, res) -> {
		});
		filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/health"), second, (req, res) -> {
		});

		assertNotEquals(first.getHeader(RequestContextFilter.REQUEST_ID_HEADER),
				second.getHeader(RequestContextFilter.REQUEST_ID_HEADER));
		assertTrue(first.getHeader(RequestContextFilter.REQUEST_ID_HEADER).length() >= 32);
	}
}
