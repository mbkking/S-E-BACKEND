package com.ong.se.platform.api.dto;
import java.util.UUID;
public record PlatformClientModuleView(UUID clientId, UUID moduleId, boolean enabled) {}
