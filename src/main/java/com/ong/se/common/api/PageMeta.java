package com.ong.se.common.api;

/**
 * Métadonnées de pagination. La page commence à 0.
 */
public record PageMeta(int page, int size, long totalElements, int totalPages, String sort) {
}
