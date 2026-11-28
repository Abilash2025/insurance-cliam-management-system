package com.icms.auth.exception;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleEmailAlreadyExists(
            EmailAlreadyExistsException exception
    ) {

        Map<String, String> response = new HashMap<>();

        response.put("error", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }
	
	@ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            MethodArgumentNotValidException exception
    ) {

        Map<String, String> errors = new HashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        return ResponseEntity
                .badRequest()
                .body(errors);
    }
	
	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<Map<String, String>> handleInvalidCredentialsException(InvalidCredentialsException exception){
		
		Map<String, String> response = new HashMap<>();

        response.put("error", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(response);
	}
	
	@ExceptionHandler(UserDisabledException.class)
	public ResponseEntity<Map<String, String>> handleUserDisabledException(UserDisabledException exception){
		
		Map<String, String> response = new HashMap<>();

        response.put("error", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(response);
	}
	
	@ExceptionHandler(CustomerLinkPendingException.class)
	public ResponseEntity<Map<String, String>> handleCustomerLinkPendingException(CustomerLinkPendingException exception){
		
		Map<String, String> response = new HashMap<>();

        response.put("error", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
	}
	
	@ExceptionHandler(InvalidRefreshTokenException.class)
	public ResponseEntity<Map<String, String>> handleInvalidRefreshToken(
	        InvalidRefreshTokenException exception
	) {
	    Map<String, String> response = new HashMap<>();
	    response.put("error", exception.getMessage());

	    return ResponseEntity
	            .status(HttpStatus.UNAUTHORIZED)
	            .body(response);
	}

	@ExceptionHandler(RefreshTokenReuseException.class)
	public ResponseEntity<Map<String, String>> handleRefreshTokenReuse(
	        RefreshTokenReuseException exception
	) {
	    Map<String, String> response = new HashMap<>();
	    response.put("error", exception.getMessage());

	    return ResponseEntity
	            .status(HttpStatus.UNAUTHORIZED)
	            .body(response);
	}
}
