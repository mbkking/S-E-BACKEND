// Classe Java ValidationException du backend S&E.
package com.ong.se.common.error;

import java.util.List;

public class ValidationException extends ApiException {

	public ValidationException(String field, String message) {
		super(ErrorCode.VALIDATION_ERROR, "Un ou plusieurs champs sont invalides.",
				List.of(new FieldErrorItem(field, "INVALID", message)));
	}

	public ValidationException(List<FieldErrorItem> fieldErrors) {
		super(ErrorCode.VALIDATION_ERROR, "Un ou plusieurs champs sont invalides.", fieldErrors);
	}
}
