package io.github.bharathgopalswamy.accessgate.service;

import java.util.List;

/** Granting this access would break a segregation-of-duties rule (HTTP 409). */
public class SodConflictException extends RuntimeException {

    private final List<String> conflicts;

    public SodConflictException(List<String> conflicts) {
        super("This access conflicts with access you already have or have requested.");
        this.conflicts = List.copyOf(conflicts);
    }

    public List<String> getConflicts() {
        return conflicts;
    }
}
