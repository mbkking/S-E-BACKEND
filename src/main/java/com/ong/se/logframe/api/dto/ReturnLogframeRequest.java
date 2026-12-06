// DTO ReturnLogframeRequest du module M2.
package com.ong.se.logframe.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motif obligatoire pour retourner ou rejeter un cadre logique soumis. */
public record ReturnLogframeRequest(@NotBlank @Size(max = 5000) String reason) {
}
