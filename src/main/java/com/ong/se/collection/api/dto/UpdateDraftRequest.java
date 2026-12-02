// DTO UpdateDraftRequest du module M4.
package com.ong.se.collection.api.dto;
import java.math.BigDecimal; import jakarta.validation.constraints.Size;
public record UpdateDraftRequest(@Size(max=200000) String payloadJson, BigDecimal latitude, BigDecimal longitude) {}
