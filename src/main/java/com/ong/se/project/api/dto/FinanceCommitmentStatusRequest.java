// DTO applicatif chaine financiere : changement de statut d'engagement (B33).
package com.ong.se.project.api.dto;

public record FinanceCommitmentStatusRequest(String status, String reason) {}
