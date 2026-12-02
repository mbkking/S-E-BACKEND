// DTO SuspendProjectRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SuspendProjectRequest(@NotBlank @Size(max = 2000) String reason) {}
