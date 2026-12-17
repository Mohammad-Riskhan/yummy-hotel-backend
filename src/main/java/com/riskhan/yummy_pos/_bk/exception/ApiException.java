package com.riskhan.yummy_pos._bk.exception;

import java.util.Map;

import lombok.Getter;

/** Base for all expected errors. The message is shown to the user. */
@Getter
public class ApiException extends RuntimeException {

	private final ErrorCode code;
	private final transient Map<String, String> fieldErrors;

	public ApiException(ErrorCode code, String message) {
		this(code, message, Map.of());
	}

	public ApiException(ErrorCode code, String message, Map<String, String> fieldErrors) {
		super(message);
		this.code = code;
		this.fieldErrors = fieldErrors;
	}

}
