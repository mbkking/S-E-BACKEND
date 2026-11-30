package com.ong.se.common.error;

/**
 * Erreur de validation d'un champ, exposée dans {@code fieldErrors}.
 */
public record FieldErrorItem(String field, String code, String message) {
}
