// DTO DisaggregationView du module M3.
package com.ong.se.indicator.api.dto;
import java.util.UUID;
public record DisaggregationView(UUID id, UUID indicatorId, String dimension, String valuesJson) {}
