// DTO d'archivage d'un bailleur.
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.Size;

public record ArchiveDonorRequest(@Size(max = 2000) String reason) {
}
