// DTO LinkObjectivesRequest du module M2.
package com.ong.se.logframe.api.dto;

import java.util.Set;
import java.util.UUID;

public record LinkObjectivesRequest(Set<UUID> objectiveIds) {
}
