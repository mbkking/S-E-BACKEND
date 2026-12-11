package com.ong.se.logframe.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCausalLinkRequest(
        @NotNull UUID targetResultId,
        @Size(max = 50) String linkType,
        @Size(max = 2000) String description) {
}
