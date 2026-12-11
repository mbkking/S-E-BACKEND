package com.ong.se.transversal.api.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;

public record ReportTemplateRequest(@NotBlank String code, @NotBlank String name, @NotBlank String reportType, String description, List<String> sections, Boolean active) {}
