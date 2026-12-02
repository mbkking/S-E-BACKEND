// DTO UpdateFormRequest du module M4.
package com.ong.se.collection.api.dto;
import jakarta.validation.constraints.Size;
public record UpdateFormRequest(@Size(max=80) String code, @Size(max=255) String title, @Size(max=5000) String description, @Size(max=100000) String draftSchemaJson) {}
