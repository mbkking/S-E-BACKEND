// Classe Java ProblemDetailsFactoryTest du backend S&E.
package com.ong.se.common.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.ong.se.common.web.RequestContextFilter;

class ProblemDetailsFactoryTest {

	private static final Instant NOW = Instant.parse("2026-11-30T10:15:30Z");

	private final ProblemDetailsFactory factory =
			new ProblemDetailsFactory(Clock.fixed(NOW, ZoneOffset.UTC));

	@Test
	void buildsRfc9457ProblemWithApplicationCodeAndRequestId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/unknown");
		MockHttpServletResponse response = new MockHttpServletResponse();
		new RequestContextFilter().doFilter(request, response, (req, res) -> {
			ProblemDetail problem = factory.create(ErrorCode.VALIDATION_ERROR,
					"Un ou plusieurs champs sont invalides.",
					List.of(new FieldErrorItem("email", "NotBlank", "ne doit pas être vide")));

			assertEquals(400, problem.getStatus());
			assertEquals("VALIDATION_ERROR", problem.getProperties().get("code"));
			assertEquals(NOW.toString(), problem.getProperties().get("timestamp"));
			assertNotNull(problem.getProperties().get("requestId"));
			assertEquals(List.of(new FieldErrorItem("email", "NotBlank", "ne doit pas être vide")),
					problem.getProperties().get("fieldErrors"));
		});
	}

	@Test
	void omitsFieldErrorsWhenEmpty() {
		ProblemDetail problem = factory.create(ErrorCode.NOT_FOUND, "Ressource introuvable.", null);
		assertEquals(404, problem.getStatus());
		assertEquals(false, problem.getProperties().containsKey("fieldErrors"));
	}
}
