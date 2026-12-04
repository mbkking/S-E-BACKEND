// DTO DashboardSectionView du module M6.
package com.ong.se.dashboard.api.dto;
import java.util.List;
import java.util.Map;
public record DashboardSectionView(String section, String sourceStatus, List<MetricView> metrics, Map<String, Object> details) {}
