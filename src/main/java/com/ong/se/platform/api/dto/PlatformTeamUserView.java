package com.ong.se.platform.api.dto;
import java.util.UUID;
public record PlatformTeamUserView(UUID id, String email, String firstName, String lastName, String role, boolean active, String temporaryPassword) {}
