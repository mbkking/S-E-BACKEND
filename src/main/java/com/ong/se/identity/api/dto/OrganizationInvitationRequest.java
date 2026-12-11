package com.ong.se.identity.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record OrganizationInvitationRequest(@NotBlank @Email String email, UUID roleId, Integer expiresInHours, String note) {}
