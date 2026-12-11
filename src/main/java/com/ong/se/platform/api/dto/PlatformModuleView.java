package com.ong.se.platform.api.dto;
import java.util.UUID;
public record PlatformModuleView(UUID id, String code, String name, String description, boolean active) {}
