package com.riskhan.yummy_pos._bk.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
	ACCOUNT_LOCKED(HttpStatus.UNAUTHORIZED),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
	ACCESS_DENIED(HttpStatus.FORBIDDEN),
	PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN),
	APPROVAL_REQUIRED(HttpStatus.FORBIDDEN),
	APPROVAL_INVALID(HttpStatus.FORBIDDEN),
	NOT_FOUND(HttpStatus.NOT_FOUND),
	CONFLICT(HttpStatus.CONFLICT),
	LAST_ADMIN(HttpStatus.CONFLICT),
	RECIPE_REQUIRED(HttpStatus.CONFLICT),
	ORDER_NOT_OPEN(HttpStatus.CONFLICT),
	TABLE_OCCUPIED(HttpStatus.CONFLICT),
	PAYMENT_MISMATCH(HttpStatus.CONFLICT),
	FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

	private final HttpStatus status;

}
