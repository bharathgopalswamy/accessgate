package io.github.bharathgopalswamy.accessgate.service;

/** The signed-in person may not take this action on this record (HTTP 403). */
public class ActionNotAllowedException extends RuntimeException {
    public ActionNotAllowedException(String message) {
        super(message);
    }
}
