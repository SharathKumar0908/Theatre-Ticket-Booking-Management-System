package com.theatre.exception;

/** Thrown when a booking does not exist -> HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
