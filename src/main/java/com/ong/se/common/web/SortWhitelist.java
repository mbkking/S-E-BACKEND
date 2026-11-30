package com.ong.se.common.web;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;

import com.ong.se.common.error.ValidationException;

/**
 * Liste blanche des champs de tri autorisés pour une ressource.
 * Tout champ ou toute direction non autorisé produit une erreur 400.
 */
public final class SortWhitelist {

	private final Set<String> allowedFields;
	private final Sort defaultSort;

	private SortWhitelist(Set<String> allowedFields, Sort defaultSort) {
		this.allowedFields = Set.copyOf(allowedFields);
		this.defaultSort = defaultSort;
	}

	public static SortWhitelist of(String... allowedFields) {
		if (allowedFields == null || allowedFields.length == 0) {
			throw new IllegalArgumentException("Au moins un champ de tri doit être autorisé");
		}
		Sort sort = Sort.by(Sort.Order.asc(allowedFields[0]));
		return new SortWhitelist(Set.of(allowedFields), sort);
	}

	public SortWhitelist withDefault(String field, Sort.Direction direction) {
		if (!allowedFields.contains(field)) {
			throw new IllegalArgumentException("Champ de tri par défaut non autorisé : " + field);
		}
		return new SortWhitelist(allowedFields, Sort.by(new Sort.Order(direction, field)));
	}

	public Sort resolve(List<String> sortParameters) {
		if (sortParameters == null || sortParameters.isEmpty()) {
			return defaultSort;
		}
		List<Sort.Order> orders = sortParameters.stream().map(this::parse).toList();
		return Sort.by(orders);
	}

	private Sort.Order parse(String parameter) {
		String[] parts = parameter.split(",", -1);
		if (parts.length > 2) {
			throw new ValidationException("sort", "Format attendu : champ[,asc|desc]");
		}
		String field = parts[0].trim();
		if (!allowedFields.contains(field)) {
			throw new ValidationException("sort", "Champ de tri non autorisé : " + field);
		}
		Sort.Direction direction = Sort.Direction.ASC;
		if (parts.length == 2) {
			String directionValue = parts[1].trim();
			if ("desc".equalsIgnoreCase(directionValue)) {
				direction = Sort.Direction.DESC;
			}
			else if (!"asc".equalsIgnoreCase(directionValue)) {
				throw new ValidationException("sort", "Direction de tri non autorisée : " + directionValue);
			}
		}
		return new Sort.Order(direction, field);
	}
}
