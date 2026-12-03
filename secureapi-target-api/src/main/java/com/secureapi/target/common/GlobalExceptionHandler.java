package com.secureapi.target.common;

import com.secureapi.target.authorization.ScenarioRegistry;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final ScenarioRegistry scenarios;

	public GlobalExceptionHandler(ScenarioRegistry scenarios) {
		this.scenarios = scenarios;
	}

	@ExceptionHandler(ObjectAccessDeniedException.class)
	ResponseEntity<?> handleObjectAccessDenied(ObjectAccessDeniedException ex, HttpServletRequest request) {
		return switch (scenarios.current().denialStyle()) {
			case FORBIDDEN -> error(HttpStatus.FORBIDDEN, ex.getMessage(), request);
			case NOT_FOUND -> error(HttpStatus.NOT_FOUND, ApiErrorMessages.STUDENT_NOT_FOUND, request);
			case OK_WITH_ERROR_BODY -> ResponseEntity.ok(SoftDenialResponse.accessDenied());
		};
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		return error(HttpStatus.NOT_FOUND, ex.getMessage(), request);
	}

	@ExceptionHandler(ForbiddenOperationException.class)
	ResponseEntity<ApiError> handleForbidden(ForbiddenOperationException ex, HttpServletRequest request) {
		return error(HttpStatus.FORBIDDEN, ex.getMessage(), request);
	}

	@ExceptionHandler(AuthenticationFailedException.class)
	ResponseEntity<ApiError> handleAuthenticationFailed(AuthenticationFailedException ex, HttpServletRequest request) {
		return error(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
	}

	@ExceptionHandler(BadRequestException.class)
	ResponseEntity<ApiError> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
		return error(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(fe -> fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
		ApiError body = new ApiError(Instant.now(), HttpStatus.BAD_REQUEST.value(),
				HttpStatus.BAD_REQUEST.getReasonPhrase(), "Validation failed", request.getRequestURI(), fieldErrors);
		return ResponseEntity.badRequest().body(body);
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	ResponseEntity<ApiError> handleUnreadable(Exception ex, HttpServletRequest request) {
		return error(HttpStatus.BAD_REQUEST, "Malformed request", request);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ApiError> handleConflict(DataIntegrityViolationException ex, HttpServletRequest request) {
		log.debug("Data integrity violation on {}", request.getRequestURI(), ex);
		return error(HttpStatus.CONFLICT, "Request conflicts with existing data", request);
	}

	private static ResponseEntity<ApiError> error(HttpStatus status, String message, HttpServletRequest request) {
		return ResponseEntity.status(status)
				.body(ApiError.of(status.value(), status.getReasonPhrase(), message, request.getRequestURI()));
	}
}
