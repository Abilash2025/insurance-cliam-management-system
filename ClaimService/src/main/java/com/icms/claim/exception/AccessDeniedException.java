package com.icms.claim.exception;

public class AccessDeniedException extends RuntimeException{

	public AccessDeniedException(String message) {
		super(message);
	}
}
