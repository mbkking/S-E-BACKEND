// DTO DashboardPeriodView du module M6 : période couverte par un agrégat.
package com.ong.se.dashboard.api.dto;

import java.time.LocalDate;

public record DashboardPeriodView(LocalDate from, LocalDate to, String granularity, String label) {
}
