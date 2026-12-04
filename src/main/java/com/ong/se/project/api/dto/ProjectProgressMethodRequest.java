// DTO ProjectProgressMethodRequest (A2.3).
package com.ong.se.project.api.dto;
import jakarta.validation.constraints.NotBlank;
public record ProjectProgressMethodRequest(@NotBlank String progressMethod) {}
