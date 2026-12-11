package com.ong.se.platform.api.dto;
import jakarta.validation.constraints.NotBlank;
public record PlatformClientStatusRequest(@NotBlank String status) {}
