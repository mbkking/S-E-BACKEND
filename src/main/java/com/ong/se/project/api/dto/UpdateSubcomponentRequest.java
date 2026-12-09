// DTO UpdateSubcomponentRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;
import java.math.BigDecimal;
import jakarta.validation.constraints.Size;
public record UpdateSubcomponentRequest(@Size(max=50) String code, @Size(max=200) String name, @Size(max=5000) String description, Integer sortOrder, BigDecimal budget) {}
