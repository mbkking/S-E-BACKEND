// DTO DuplicateCaseView du module M8.
package com.ong.se.beneficiary.api.dto;
import java.math.BigDecimal; import java.util.UUID;
public record DuplicateCaseView(UUID id, UUID beneficiaryId, UUID candidateBeneficiaryId, BigDecimal score, String status, String resolution) {}
