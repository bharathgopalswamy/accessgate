package io.github.bharathgopalswamy.accessgate.rules;

/**
 * What a person can see in AccessGate. Approving is not a role: whoever is the requester's manager
 * or the system's owner decides at that step.
 */
public enum Role {
    EMPLOYEE,
    MANAGER,
    AUDITOR
}
