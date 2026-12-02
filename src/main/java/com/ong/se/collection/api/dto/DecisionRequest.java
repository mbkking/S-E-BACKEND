// DTO DecisionRequest du module M4.
package com.ong.se.collection.api.dto;
import jakarta.validation.constraints.Size;
public record DecisionRequest(@Size(max=2000) String reason) {}
