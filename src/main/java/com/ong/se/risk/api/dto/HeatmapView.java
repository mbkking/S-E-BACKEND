// DTO HeatmapView du module M9.
package com.ong.se.risk.api.dto;
import java.util.List; import java.util.UUID;
public record HeatmapView(UUID projectId, List<Cell> cells) { public record Cell(int probability, int impact, long count, String severity) {} }
