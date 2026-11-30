package com.ong.se.common.api;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Charge utile paginée : {@code content} + {@code page}.
 */
public record PageResponse<T>(List<T> content, PageMeta page) {

	public static <T> PageResponse<T> of(Page<T> source, String sort) {
		PageMeta meta = new PageMeta(
				source.getNumber(),
				source.getSize(),
				source.getTotalElements(),
				source.getTotalPages(),
				sort);
		return new PageResponse<>(source.getContent(), meta);
	}
}
