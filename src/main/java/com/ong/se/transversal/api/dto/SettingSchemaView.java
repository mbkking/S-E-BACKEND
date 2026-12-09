// DTO SettingSchemaView du module M11 (B16).
package com.ong.se.transversal.api.dto;

/**
 * Description d'une cle de parametre reconnue : type attendu, valeur par
 * defaut et usage. Permet au front de valider les preferences d'affichage
 * sans convention implicite.
 */
public record SettingSchemaView(String key, String type, String description, Object defaultValue) {
}
