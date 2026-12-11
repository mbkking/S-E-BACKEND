package com.ong.se.platform.api.dto;
import jakarta.validation.constraints.NotBlank;
public record PlatformInvitationAcceptRequest(@NotBlank String token) {}
