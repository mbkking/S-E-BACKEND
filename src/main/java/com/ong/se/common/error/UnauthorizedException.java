package com.ong.se.common.error;

public class UnauthorizedException extends ApiException {

	public UnauthorizedException(String detail) {
		super(ErrorCode.UNAUTHENTICATED, detail);
	}
}
