// DTO CreateLogframeRequest du module M2.
package com.ong.se.logframe.api.dto;

import jakarta.validation.constraints.Size;

public record CreateLogframeRequest(
		@Size(max = 255) String title,
		@Size(max = 5000) String description,
		@Size(max = 10000) String problemStatement,
		@Size(max = 10000) String causes,
		@Size(max = 10000) String expectedChanges,
		@Size(max = 10000) String resultChain,
		@Size(max = 10000) String externalConditions) {
}
