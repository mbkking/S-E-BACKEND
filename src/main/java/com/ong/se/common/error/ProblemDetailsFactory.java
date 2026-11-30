package com.ong.se.common.error;

import java.time.Clock;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.ong.se.common.web.RequestContext;

/**
 * Construit des réponses d'erreur conformes à la RFC 9457, enrichies du code
 * applicatif, du {@code requestId} et de l'horodatage serveur UTC.
 */
@Component
public class ProblemDetailsFactory {

	private final Clock clock;

	public ProblemDetailsFactory(Clock clock) {
		this.clock = clock;
	}

	public ProblemDetail create(ErrorCode errorCode, String detail, List<FieldErrorItem> fieldErrors) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.status(), detail);
		problem.setType(errorCode.type());
		problem.setTitle(errorCode.title());
		problem.setProperty("code", errorCode.name());
		problem.setProperty("requestId", RequestContext.requestId());
		problem.setProperty("timestamp", clock.instant().toString());
		if (fieldErrors != null && !fieldErrors.isEmpty()) {
			problem.setProperty("fieldErrors", fieldErrors);
		}
		return problem;
	}

	public ResponseEntity<ProblemDetail> response(ErrorCode errorCode, String detail, List<FieldErrorItem> fieldErrors) {
		return ResponseEntity.status(errorCode.status())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(create(errorCode, detail, fieldErrors));
	}
}
