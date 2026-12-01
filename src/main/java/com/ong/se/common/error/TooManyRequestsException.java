// Classe Java TooManyRequestsException du backend S&E.
package com.ong.se.common.error;

public class TooManyRequestsException extends ApiException {

	public TooManyRequestsException(String detail) {
		super(ErrorCode.TOO_MANY_REQUESTS, detail);
	}
}
