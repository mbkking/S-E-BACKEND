// DTO DashboardFilter du module M6.
package com.ong.se.dashboard.api.dto;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
public record DashboardFilter(List<UUID> projectIds, LocalDate from, LocalDate to, List<UUID> regionIds, List<UUID> componentIds, String groupBy) {}
