// DTO RejectRealisationRequest du module M3.
package com.ong.se.indicator.api.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record RejectRealisationRequest(@NotBlank @Size(max=2000) String reason) {}
