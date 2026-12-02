// DTO CloseProjectRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.Size;

public record CloseProjectRequest(@Size(max = 2000) String note) {}
