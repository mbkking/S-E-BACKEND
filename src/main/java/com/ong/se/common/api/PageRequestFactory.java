package com.ong.se.common.api;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.ong.se.common.error.ValidationException;
import com.ong.se.common.web.SortWhitelist;

/**
 * Construit un {@link Pageable} à partir des paramètres {@code page}, {@code size}
 * et {@code sort}. La page commence à 0 ; la taille est plafonnée à 100.
 */
@Component
public class PageRequestFactory {

	public static final int DEFAULT_SIZE = 20;
	public static final int MAX_SIZE = 100;

	public Pageable create(Integer page, Integer size, List<String> sort, SortWhitelist whitelist) {
		int resolvedPage = page == null ? 0 : page;
		int resolvedSize = size == null ? DEFAULT_SIZE : size;

		if (resolvedPage < 0) {
			throw new ValidationException("page", "doit être supérieure ou égale à 0");
		}
		if (resolvedSize < 1 || resolvedSize > MAX_SIZE) {
			throw new ValidationException("size", "doit être compris entre 1 et " + MAX_SIZE);
		}

		Sort resolvedSort = whitelist.resolve(sort);
		return PageRequest.of(resolvedPage, resolvedSize, resolvedSort);
	}
}
