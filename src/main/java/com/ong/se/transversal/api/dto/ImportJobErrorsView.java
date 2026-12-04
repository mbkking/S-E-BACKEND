// DTO ImportJobErrorsView du module M11.
package com.ong.se.transversal.api.dto;
import java.util.List; import java.util.UUID;
public record ImportJobErrorsView(UUID jobId, List<Object> errors) {}
