// DTO CorrectiveActionProgressRequest du module M5.
package com.ong.se.execution.api.dto;
public record CorrectiveActionProgressRequest(String progressComment, Integer progressPercent, String status) {}
