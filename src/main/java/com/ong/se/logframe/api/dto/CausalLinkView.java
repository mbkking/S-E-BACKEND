package com.ong.se.logframe.api.dto;

import java.time.Instant;
import java.util.UUID;

public record CausalLinkView(
        UUID id,
        UUID logframeId,
        UUID sourceResultId,
        UUID targetResultId,
        String linkType,
        String description,
        Instant createdAt) {
}
