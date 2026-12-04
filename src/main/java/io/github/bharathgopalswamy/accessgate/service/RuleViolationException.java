package io.github.bharathgopalswamy.accessgate.service;

import java.util.List;

/** The input breaks one or more business rules (HTTP 422). Every problem is listed. */
public class RuleViolationException extends RuntimeException {

    private final List<String> problems;

    public RuleViolationException(List<String> problems) {
        super(String.join(" ", problems));
        this.problems = List.copyOf(problems);
    }

    public RuleViolationException(String problem) {
        this(List.of(problem));
    }

    public List<String> getProblems() {
        return problems;
    }
}
