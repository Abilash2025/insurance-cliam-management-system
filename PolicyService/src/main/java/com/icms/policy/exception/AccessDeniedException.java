package com.icms.policy.exception;

public class AccessDeniedException extends RuntimeException{
	public AccessDeniedException(String message) {
        super(message);
    }
}
