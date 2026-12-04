// DTO DuplicateCheckRequest du module M8.
package com.ong.se.beneficiary.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record DuplicateCheckRequest(UUID projectId, Candidate candidate) { public record Candidate(String fullName, LocalDate birthDate, UUID householdId, UUID villageId) {} }
