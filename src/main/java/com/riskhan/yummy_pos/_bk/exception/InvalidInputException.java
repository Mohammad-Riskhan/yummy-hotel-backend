package com.riskhan.yummy_pos._bk.exception;

import java.util.Map;

/** Input that passed DTO validation but failed a check in a service. */
public class InvalidInputException extends ApiException {

	public InvalidInputException(String field, String message) {
		super(ErrorCode.VALIDATION_FAILED, message, Map.of(field, message));
	}

}
