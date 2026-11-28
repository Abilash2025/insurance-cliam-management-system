package com.icms.auth.exception;

public class CustomerLinkPendingException extends RuntimeException {

    public CustomerLinkPendingException() {
        super("Customer profile linking is still in progress. Please try again shortly.");
    }
}