package com.riskhan.yummy_pos._bk.exception;

public class NotFoundException extends ApiException {

	public NotFoundException(String message) {
		super(ErrorCode.NOT_FOUND, message);
	}

}
