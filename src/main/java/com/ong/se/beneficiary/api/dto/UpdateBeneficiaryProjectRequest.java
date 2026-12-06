// DTO UpdateBeneficiaryProjectRequest du module M8 : mise a jour d une inscription.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateBeneficiaryProjectRequest(
        String directIndirect,
        String beneficiaryType,
        String category,
        UUID zoneId,
        String status,
        LocalDate exitDate,
        String notes) {
}
