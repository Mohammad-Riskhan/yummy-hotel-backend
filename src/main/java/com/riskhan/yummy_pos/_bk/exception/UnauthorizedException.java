package com.riskhan.yummy_pos._bk.exception;

public class UnauthorizedException extends ApiException {

	public UnauthorizedException(ErrorCode code, String message) {
		super(code, message);
	}

}
