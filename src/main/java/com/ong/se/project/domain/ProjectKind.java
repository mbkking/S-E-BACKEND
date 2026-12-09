// Enum Java ProjectKind du module M1 Projets et programmes.
package com.ong.se.project.domain;

/**
 * Nature d'une entree du portefeuille : projet operationnel ou programme qui
 * regroupe des projets. Un programme ne peut pas dependre d'un autre programme.
 */
public enum ProjectKind {
	PROJECT,
	PROGRAM
}
