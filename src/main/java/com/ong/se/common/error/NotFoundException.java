// Classe Java NotFoundException du backend S&E.
package com.ong.se.common.error;

public class NotFoundException extends ApiException {

	public NotFoundException(String detail) {
		super(ErrorCode.NOT_FOUND, detail);
	}
}
