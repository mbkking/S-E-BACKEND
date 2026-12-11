package com.ong.se.transversal.api.dto;

import java.util.List;
import java.util.UUID;

public record ReportTemplateView(UUID id, String code, String name, String reportType, String description,
		List<String> sections, boolean active) {
}
