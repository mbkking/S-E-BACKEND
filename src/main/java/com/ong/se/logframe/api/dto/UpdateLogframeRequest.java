// DTO UpdateLogframeRequest du module M2.
package com.ong.se.logframe.api.dto;
import jakarta.validation.constraints.Size;
public record UpdateLogframeRequest(@Size(max=255) String title, @Size(max=5000) String description) {}
