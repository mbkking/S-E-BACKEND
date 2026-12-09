// DTO applicatif chaine financiere : evenements (B31-B36).
package com.ong.se.project.api.dto;

public record FinanceEventView(String id, String date, String actor, String action, String reason) {}
