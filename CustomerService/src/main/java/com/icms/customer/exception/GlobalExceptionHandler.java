package com.icms.customer.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(CustomerNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleCustomerNotFound(CustomerNotFoundException ex,
			HttpServletRequest request) {

		ErrorResponse error = new ErrorResponse();

		error.setTimestamp(LocalDateTime.now());
		error.setStatus(HttpStatus.NOT_FOUND.value());
		error.setError("CUSTOMER_NOT_FOUND");
		error.setMessage(ex.getMessage());
		error.setPath(request.getRequestURI());

		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
	}

	@ExceptionHandler(DuplicateCustomerException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateCustomer(DuplicateCustomerException ex,
			HttpServletRequest request) {

		ErrorResponse error = new ErrorResponse();

		error.setTimestamp(LocalDateTime.now());
		error.setStatus(HttpStatus.CONFLICT.value());
		error.setError("DUPLICATE_CUSTOMER");
		error.setMessage(ex.getMessage());
		error.setPath(request.getRequestURI());

		return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
			HttpServletRequest request) {

		Map<String, String> validationErrors = new HashMap<>();

		ex.getBindingResult().getFieldErrors()
				.forEach(fieldError -> validationErrors.put(fieldError.getField(), fieldError.getDefaultMessage()));

		ErrorResponse error = new ErrorResponse();

		error.setTimestamp(LocalDateTime.now());
		error.setStatus(HttpStatus.BAD_REQUEST.value());
		error.setError("VALIDATION_ERROR");
		error.setMessage("Request validation failed");
		error.setPath(request.getRequestURI());
		error.setValidationErrors(validationErrors);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException exception,
			HttpServletRequest request) {

		ErrorResponse error = new ErrorResponse();

		error.setTimestamp(LocalDateTime.now());
		error.setStatus(HttpStatus.FORBIDDEN.value());
		error.setError("ACCESS_DENIED");
		error.setMessage(exception.getMessage());
		error.setPath(request.getRequestURI());

		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
	}

	@ExceptionHandler(AuthorizationDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAuthorizationDenied(AuthorizationDeniedException ex,
			HttpServletRequest request) {

		ErrorResponse error = new ErrorResponse();

		error.setTimestamp(LocalDateTime.now());
		error.setStatus(HttpStatus.FORBIDDEN.value());
		error.setError("Authorization Denied");
		error.setMessage("You do not have permission to perform this operation");
		error.setPath(request.getRequestURI());

		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);

	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, HttpServletRequest request) {

		logger.error("Unhandled exception while processing {} {}", request.getMethod(), request.getRequestURI(), ex);

		ErrorResponse error = new ErrorResponse();

		error.setTimestamp(LocalDateTime.now());
		error.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
		error.setError("INTERNAL_SERVER_ERROR");
		error.setMessage("An unexpected error occurred");
		error.setPath(request.getRequestURI());

		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
	}
}
