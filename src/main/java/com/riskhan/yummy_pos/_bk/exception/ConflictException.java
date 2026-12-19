package com.riskhan.yummy_pos._bk.exception;

import java.util.Map;

public class ConflictException extends ApiException {

	public ConflictException(ErrorCode code, String message) {
		super(code, message);
	}

	public ConflictException(String field, String message) {
		super(ErrorCode.CONFLICT, message, Map.of(field, message));
	}

}
