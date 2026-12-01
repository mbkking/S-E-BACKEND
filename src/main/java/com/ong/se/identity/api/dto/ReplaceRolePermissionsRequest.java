package com.ong.se.identity.api.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Remplacement complet des permissions d'un rôle (E6, U-07) : opération
 * atomique « mettre à jour la liste » (convention PUT du catalogue). La liste
 * peut être vide ; les codes inconnus sont refusés en 400.
 *
 * @param permissionCodes codes exacts souhaités (remplacement, pas d'ajout)
 */
public record ReplaceRolePermissionsRequest(
		@NotNull @Size(max = 200) List<@NotBlank String> permissionCodes) {
}
