package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import io.github.bharathgopalswamy.accessgate.repo.AccessGrantRepository;
import io.github.bharathgopalswamy.accessgate.rules.RequestRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Removes temporary access once its end date has passed. Run nightly by {@link ExpiryJob}; auditors can also run it on demand. */
@Service
public class ExpiryService {

    private final AccessGrantRepository grants;
    private final AuditService audit;
    private final Clock clock;

    public ExpiryService(AccessGrantRepository grants, AuditService audit, Clock clock) {
        this.grants = grants;
        this.audit = audit;
        this.clock = clock;
    }

    /** @return how many grants were removed */
    @Transactional
    public int expireDue() {
        LocalDate today = LocalDate.now(clock);
        Instant now = clock.instant();
        List<AccessGrant> due = grants.findByRevokedAtIsNullAndEndDateBefore(today).stream()
                .filter(g -> RequestRules.isExpired(g.getEndDate(), today))
                .toList();
        for (AccessGrant grant : due) {
            grant.revoke(now, "Expired: end date was " + grant.getEndDate());
            audit.record(null, "ACCESS_EXPIRED", AuditService.GRANT, grant.getId(),
                    grant.getUser().getUsername() + " lost " + grant.getEntitlement().getCode()
                            + ": end date " + grant.getEndDate() + " has passed.");
        }
        return due.size();
    }
}
