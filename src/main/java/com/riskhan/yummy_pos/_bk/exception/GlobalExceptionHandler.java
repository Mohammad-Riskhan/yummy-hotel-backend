package com.riskhan.yummy_pos._bk.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.riskhan.yummy_pos._bk.dto.response.ErrorResponse;
import com.riskhan.yummy_pos._bk.security.AuthUser;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(ApiException.class)
	ResponseEntity<Object> handleApi(ApiException ex) {
		return build(ex.getCode(), ex.getMessage(), ex.getFieldErrors());
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<Object> handleAuthentication(AuthenticationException ex) {
		return build(ErrorCode.UNAUTHORIZED, "Please log in to continue.", Map.of());
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex) {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof AuthUser user
				&& user.mustChangePassword()) {
			return build(ErrorCode.PASSWORD_CHANGE_REQUIRED, "Change your password to continue.", Map.of());
		}
		return build(ErrorCode.ACCESS_DENIED, "You do not have permission to do this.", Map.of());
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	ResponseEntity<Object> handleOutdated(OptimisticLockingFailureException ex) {
		return build(ErrorCode.CONFLICT, "This record was changed by someone else. Reload and try again.", Map.of());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<Object> handleIntegrity(DataIntegrityViolationException ex) {
		log.warn("Database constraint violated", ex);
		return build(ErrorCode.CONFLICT, "This conflicts with an existing record.", Map.of());
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<Object> handleUnexpected(Exception ex) {
		log.error("Unexpected error", ex);
		return build(ErrorCode.INTERNAL_ERROR, "Something went wrong. Please try again.", Map.of());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
		return build(ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields.", fieldErrors);
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return build(ErrorCode.FILE_TOO_LARGE, "Choose an image of 5 MB or less.", Map.of());
	}

	/** Gives Spring MVC's own errors (bad JSON, unknown path, wrong method) the same format. */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		HttpStatus status = HttpStatus.valueOf(statusCode.value());
		if (status.is5xxServerError()) {
			log.error("Request failed", ex);
		}
		return ResponseEntity.status(status).headers(headers)
				.body(new ErrorResponse(status.value(), status.name(), status.getReasonPhrase(), Map.of()));
	}

	private ResponseEntity<Object> build(ErrorCode code, String message, Map<String, String> fieldErrors) {
		return ResponseEntity.status(code.getStatus())
				.body(new ErrorResponse(code.getStatus().value(), code.name(), message, fieldErrors));
	}

}
