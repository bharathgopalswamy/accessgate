package io.github.bharathgopalswamy.accessgate.service;

/** The requested record does not exist (HTTP 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
