// DTO d'archivage d'un partenaire.
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.Size;

public record ArchivePartnerRequest(@Size(max = 2000) String reason) {
}
