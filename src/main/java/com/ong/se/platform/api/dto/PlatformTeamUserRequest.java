package com.ong.se.platform.api.dto;
import jakarta.validation.constraints.Email; import jakarta.validation.constraints.NotBlank;
public record PlatformTeamUserRequest(@NotBlank @Email String email, @NotBlank String firstName, @NotBlank String lastName) {}
