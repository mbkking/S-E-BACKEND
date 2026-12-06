// DTO MethodRequest du module M7.
package com.ong.se.evaluation.api.dto;

import jakarta.validation.constraints.NotBlank;

public record MethodRequest(
        @NotBlank String method,
        String sampling,
        String description,
        String verificationSource) {
}
