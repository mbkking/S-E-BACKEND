// Classe Java PageMeta du backend S&E.
package com.ong.se.common.api;

public record PageMeta(int page, int size, long totalElements, int totalPages, String sort) {
}
