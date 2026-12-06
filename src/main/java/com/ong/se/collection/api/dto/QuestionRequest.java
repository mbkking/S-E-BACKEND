// DTO QuestionRequest du module M4.
package com.ong.se.collection.api.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record QuestionRequest(@NotBlank @Size(max=120) String questionId, @NotBlank @Size(max=40) String type, @NotBlank @Size(max=500) String label,
 Boolean required, @Size(max=10000) String optionsJson, @Size(max=10000) String rulesJson,
 Integer order, @Size(max=120) String section, @Size(max=1000) String helpText, @Size(max=10000) String validationJson) {}
