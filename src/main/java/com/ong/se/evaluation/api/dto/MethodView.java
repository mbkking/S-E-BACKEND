// DTO MethodView du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.UUID;

public record MethodView(
        UUID id,
        UUID evaluationId,
        String method,
        String sampling,
        String description,
        String verificationSource) {
}
