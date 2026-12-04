// DTO RiskMatrixView du module M11.
package com.ong.se.transversal.api.dto;
import java.util.Map;
public record RiskMatrixView(int scaleMax, Map<String,Object> thresholds) {}
