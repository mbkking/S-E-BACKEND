// Classe Java ConflictException du backend S&E.
package com.ong.se.common.error;

public class ConflictException extends ApiException {

	public ConflictException(String detail) {
		super(ErrorCode.CONFLICT, detail);
	}
}
