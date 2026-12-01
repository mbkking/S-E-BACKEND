// Classe Java ForbiddenException du backend S&E.
package com.ong.se.common.error;

public class ForbiddenException extends ApiException {

	public ForbiddenException(String detail) {
		super(ErrorCode.ACCESS_DENIED, detail);
	}
}
