package com.theatre.exception;

/** Thrown when a requested seat is already booked for the same show -> HTTP 409. */
public class BookingConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BookingConflictException(String message) {
        super(message);
    }
}
