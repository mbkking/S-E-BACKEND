package com.ong.se.common.error;

import java.util.List;

/**
 * Exception applicative portant un code d'erreur stable et, le cas échéant,
 * des erreurs de champ.
 */
public class ApiException extends RuntimeException {

	private final ErrorCode errorCode;
	private final List<FieldErrorItem> fieldErrors;

	public ApiException(ErrorCode errorCode, String detail) {
		this(errorCode, detail, List.of(), null);
	}

	public ApiException(ErrorCode errorCode, String detail, List<FieldErrorItem> fieldErrors) {
		this(errorCode, detail, fieldErrors, null);
	}

	public ApiException(ErrorCode errorCode, String detail, Throwable cause) {
		this(errorCode, detail, List.of(), cause);
	}

	public ApiException(ErrorCode errorCode, String detail, List<FieldErrorItem> fieldErrors, Throwable cause) {
		super(detail, cause);
		this.errorCode = errorCode;
		this.fieldErrors = fieldErrors == null ? List.of() : List.copyOf(fieldErrors);
	}

	public ErrorCode errorCode() {
		return errorCode;
	}

	public List<FieldErrorItem> fieldErrors() {
		return fieldErrors;
	}
}
