package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import io.github.bharathgopalswamy.accessgate.domain.AuditEvent;
import io.github.bharathgopalswamy.accessgate.repo.AuditEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Writes the audit trail. Called inside the same transaction as the change it records. */
@Service
public class AuditService {

    /** Entity types used in the audit trail. */
    public static final String REQUEST = "REQUEST";
    public static final String GRANT = "GRANT";
    public static final String REVIEW = "REVIEW";
    public static final String REVIEW_ITEM = "REVIEW_ITEM";

    private final AuditEventRepository events;
    private final Clock clock;

    public AuditService(AuditEventRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    /** @param actor who did it, or null for the system (for example the nightly expiry job) */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AppUser actor, String action, String entityType, Long entityId, String details) {
        events.save(new AuditEvent(clock.instant(), actor, action, entityType, entityId, details));
    }
}
