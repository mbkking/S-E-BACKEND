// DTO CreateDisaggregationRequest du module M3.
package com.ong.se.indicator.api.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record CreateDisaggregationRequest(@NotBlank @Size(max=100) String dimension, @Size(max=5000) String valuesJson) {}
