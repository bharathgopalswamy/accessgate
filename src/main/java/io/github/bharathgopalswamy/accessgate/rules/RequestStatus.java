package io.github.bharathgopalswamy.accessgate.rules;

/** Lifecycle of an access request. Only the two pending states can be acted on. */
public enum RequestStatus {
    PENDING_MANAGER,
    PENDING_OWNER,
    APPROVED,
    REJECTED,
    CANCELLED;

    public boolean isPending() {
        return this == PENDING_MANAGER || this == PENDING_OWNER;
    }
}
