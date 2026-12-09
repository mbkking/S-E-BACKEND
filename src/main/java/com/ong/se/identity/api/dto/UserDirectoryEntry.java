// DTO UserDirectoryEntry du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.UUID;

/**
 * Entree minimale de l'annuaire des membres de l'organisation (B10).
 * Destinee aux selecteurs d'equipe projet accessibles avec
 * {@code project:manage_team}, sans exposer les donnees d'administration
 * des comptes (verrouillage, MFA, derniere connexion, roles).
 */
public record UserDirectoryEntry(UUID id, String firstName, String lastName, String fullName, String email,
		boolean active) {
}
