package com.nokia.oss.ordermanagement.exception;

public class NspApiException extends RuntimeException {

    public NspApiException(String message) {
        super(message);
    }

    public NspApiException(String message, Throwable cause) {
        super(message, cause);
    }
}