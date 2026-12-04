// DTO applicatif effacement (A1.7 MVP).
package com.ong.se.beneficiary.api.dto;
import java.util.UUID;
public record ErasureRequestCreate(String subjectType, UUID subjectId, String reason) {}
