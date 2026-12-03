package com.theatre.exception;

/** Thrown when a business rule is violated (past date, bad seat list ...) -> HTTP 400. */
public class BusinessValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessValidationException(String message) {
        super(message);
    }
}
