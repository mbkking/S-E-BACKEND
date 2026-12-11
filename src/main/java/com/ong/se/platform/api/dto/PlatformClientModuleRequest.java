package com.ong.se.platform.api.dto;
import java.util.UUID;
public record PlatformClientModuleRequest(UUID moduleId, boolean enabled) {}
