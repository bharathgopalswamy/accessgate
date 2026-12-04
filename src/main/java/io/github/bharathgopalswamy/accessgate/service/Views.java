package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import io.github.bharathgopalswamy.accessgate.domain.AccessRequest;
import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import io.github.bharathgopalswamy.accessgate.domain.AuditEvent;
import io.github.bharathgopalswamy.accessgate.domain.Entitlement;
import io.github.bharathgopalswamy.accessgate.domain.ReviewItem;
import io.github.bharathgopalswamy.accessgate.rules.RequestStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Read-only shapes returned by the API, built inside a transaction. */
public final class Views {

    private Views() {
    }

    public record Person(Long id, String username, String displayName, String jobTitle) {
        public static Person of(AppUser u) {
            return u == null ? null : new Person(u.getId(), u.getUsername(), u.getDisplayName(), u.getJobTitle());
        }
    }

    public record Me(Long id, String username, String displayName, String jobTitle, String role,
                     Person manager, List<String> ownedSystems) {
    }

    public record EntitlementView(Long id, String code, String name, String description, String riskLevel,
                                  String systemCode, String systemName, Person systemOwner) {
        public static EntitlementView of(Entitlement e) {
            return new EntitlementView(e.getId(), e.getCode(), e.getName(), e.getDescription(), e.getRiskLevel().name(),
                    e.getSystem().getCode(), e.getSystem().getName(), Person.of(e.getSystem().getOwner()));
        }
    }

    public record SodRuleView(Long id, String entitlementA, String entitlementB, String reason) {
    }

    public record RequestView(Long id, Person requester, EntitlementView entitlement, String justification,
                              LocalDate endDate, String status, Instant createdAt, Person waitingFor,
                              Person managerApprovedBy, Person ownerApprovedBy, Person closedBy,
                              String closeComment) {
        public static RequestView of(AccessRequest r) {
            AppUser waitingFor = null;
            if (r.getStatus() == RequestStatus.PENDING_MANAGER) {
                waitingFor = r.getRequester().getManager();
            } else if (r.getStatus() == RequestStatus.PENDING_OWNER) {
                waitingFor = r.getEntitlement().getSystem().getOwner();
            }
            return new RequestView(r.getId(), Person.of(r.getRequester()), EntitlementView.of(r.getEntitlement()),
                    r.getJustification(), r.getEndDate(), r.getStatus().name(), r.getCreatedAt(), Person.of(waitingFor),
                    Person.of(r.getManagerApprovedBy()), Person.of(r.getOwnerApprovedBy()), Person.of(r.getClosedBy()),
                    r.getCloseComment());
        }
    }

    public record GrantView(Long id, Person holder, EntitlementView entitlement, Instant grantedAt, LocalDate endDate,
                            Long requestId, Instant revokedAt, String revokeReason) {
        public static GrantView of(AccessGrant g) {
            return new GrantView(g.getId(), Person.of(g.getUser()), EntitlementView.of(g.getEntitlement()),
                    g.getGrantedAt(), g.getEndDate(), g.getRequest() == null ? null : g.getRequest().getId(),
                    g.getRevokedAt(), g.getRevokeReason());
        }
    }

    public record ReviewItemView(Long id, Long campaignId, String campaignName, GrantView grant, Person reviewer,
                                 String decision, String comment, Instant decidedAt) {
        public static ReviewItemView of(ReviewItem i) {
            return new ReviewItemView(i.getId(), i.getCampaign().getId(), i.getCampaign().getName(),
                    GrantView.of(i.getGrant()), Person.of(i.getReviewer()),
                    i.getDecision() == null ? null : i.getDecision().name(), i.getComment(), i.getDecidedAt());
        }
    }

    public record CampaignView(Long id, String name, Person startedBy, Instant startedAt, Instant closedAt,
                               int items, int kept, int revoked, int undecided) {
    }

    public record CloseSummary(Long campaignId, int kept, int revoked, int undecided) {
    }

    public record SodViolationView(Person holder, String entitlementA, String entitlementB, String reason) {
    }

    public record AuditView(Long id, Instant occurredAt, Person actor, String action, String entityType,
                            Long entityId, String details) {
        public static AuditView of(AuditEvent e) {
            return new AuditView(e.getId(), e.getOccurredAt(), Person.of(e.getActor()), e.getAction(),
                    e.getEntityType(), e.getEntityId(), e.getDetails());
        }
    }
}
