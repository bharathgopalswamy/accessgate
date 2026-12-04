package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import io.github.bharathgopalswamy.accessgate.domain.AccessRequest;
import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import io.github.bharathgopalswamy.accessgate.domain.Entitlement;
import io.github.bharathgopalswamy.accessgate.repo.AccessGrantRepository;
import io.github.bharathgopalswamy.accessgate.repo.AccessRequestRepository;
import io.github.bharathgopalswamy.accessgate.repo.EntitlementRepository;
import io.github.bharathgopalswamy.accessgate.repo.SodRuleRepository;
import io.github.bharathgopalswamy.accessgate.rules.ApprovalRules;
import io.github.bharathgopalswamy.accessgate.rules.RequestRules;
import io.github.bharathgopalswamy.accessgate.rules.RequestStatus;
import io.github.bharathgopalswamy.accessgate.rules.SodRules;
import io.github.bharathgopalswamy.accessgate.service.Views.GrantView;
import io.github.bharathgopalswamy.accessgate.service.Views.RequestView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Submitting, approving, rejecting and cancelling access requests. */
@Service
@Transactional
public class AccessRequestService {

    static final Set<RequestStatus> PENDING = Set.of(RequestStatus.PENDING_MANAGER, RequestStatus.PENDING_OWNER);
    static final int MIN_REJECTION_COMMENT = 5;

    private final AccessRequestRepository requests;
    private final AccessGrantRepository grants;
    private final EntitlementRepository entitlements;
    private final SodRuleRepository sodRules;
    private final AuditService audit;
    private final Clock clock;

    public AccessRequestService(AccessRequestRepository requests, AccessGrantRepository grants,
                                EntitlementRepository entitlements, SodRuleRepository sodRules,
                                AuditService audit, Clock clock) {
        this.requests = requests;
        this.grants = grants;
        this.entitlements = entitlements;
        this.sodRules = sodRules;
        this.audit = audit;
        this.clock = clock;
    }

    public RequestView submit(AppUser requester, Long entitlementId, String justification, LocalDate endDate) {
        Entitlement entitlement = entitlements.findById(entitlementId)
                .orElseThrow(() -> new NotFoundException("No such access: " + entitlementId));
        LocalDate today = LocalDate.now(clock);

        boolean held = grants.existsByUserIdAndEntitlementIdAndRevokedAtIsNull(requester.getId(), entitlementId);
        boolean pending = requests.existsByRequesterIdAndEntitlementIdAndStatusIn(requester.getId(), entitlementId, PENDING);
        List<String> problems = RequestRules.validateNewRequest(entitlement.getRiskLevel(), today, endDate,
                held, pending, justification);
        if (!problems.isEmpty()) {
            throw new RuleViolationException(problems);
        }

        List<String> conflicts = describe(SodRules.conflictsFor(entitlementId,
                heldOrPending(requester.getId()), loadRules()));
        if (!conflicts.isEmpty()) {
            throw new SodConflictException(conflicts);
        }

        RequestStatus initial = ApprovalRules.initialStatus(requester.getManagerId());
        AccessRequest request = requests.save(new AccessRequest(requester, entitlement, justification.strip(),
                endDate, initial, clock.instant()));
        audit.record(requester, "REQUEST_SUBMITTED", AuditService.REQUEST, request.getId(),
                requester.getUsername() + " requested " + entitlement.getCode()
                        + (endDate == null ? " with no end date" : " until " + endDate)
                        + ". Reason: " + request.getJustification());
        return RequestView.of(request);
    }

    public RequestView approve(AppUser actor, Long requestId, String comment) {
        AccessRequest request = load(requestId);
        AppUser requester = request.getRequester();
        long ownerId = request.getEntitlement().getSystem().getOwner().getId();
        ApprovalRules.refusal(request.getStatus(), actor.getId(), requester.getId(), requester.getManagerId(), ownerId)
                .ifPresent(reason -> {
                    throw new ActionNotAllowedException(reason);
                });

        RequestStatus before = request.getStatus();
        RequestStatus next = ApprovalRules.afterApproval(before, requester.getManagerId(), ownerId);
        if (next == RequestStatus.APPROVED) {
            // Check again at the last step: other access may have been granted since the request was made.
            Set<Long> held = activeEntitlements(requester.getId());
            List<String> conflicts = describe(SodRules.conflictsFor(request.getEntitlement().getId(), held, loadRules()));
            if (!conflicts.isEmpty()) {
                throw new SodConflictException(conflicts);
            }
        }

        Instant now = clock.instant();
        request.approve(actor, now, next);
        String step = before == RequestStatus.PENDING_MANAGER ? "manager" : "system owner";
        audit.record(actor, "REQUEST_APPROVED", AuditService.REQUEST, request.getId(),
                actor.getUsername() + " approved as " + step
                        + (next == RequestStatus.APPROVED && before == RequestStatus.PENDING_MANAGER
                        ? " (also the system owner, so no second approval is needed)" : "")
                        + (blank(comment) ? "" : ". Comment: " + comment.strip()));

        if (next == RequestStatus.APPROVED) {
            AccessGrant grant = grants.save(new AccessGrant(requester, request.getEntitlement(), request, now,
                    request.getEndDate()));
            audit.record(actor, "ACCESS_GRANTED", AuditService.GRANT, grant.getId(),
                    requester.getUsername() + " now has " + request.getEntitlement().getCode()
                            + (grant.getEndDate() == null ? "" : " until " + grant.getEndDate())
                            + " (request #" + request.getId() + ")");
        }
        return RequestView.of(request);
    }

    public RequestView reject(AppUser actor, Long requestId, String comment) {
        AccessRequest request = load(requestId);
        AppUser requester = request.getRequester();
        long ownerId = request.getEntitlement().getSystem().getOwner().getId();
        ApprovalRules.refusal(request.getStatus(), actor.getId(), requester.getId(), requester.getManagerId(), ownerId)
                .ifPresent(reason -> {
                    throw new ActionNotAllowedException(reason);
                });
        if (blank(comment) || comment.strip().length() < MIN_REJECTION_COMMENT) {
            throw new RuleViolationException("Say why the request is rejected, so the requester knows what to do next.");
        }
        request.close(RequestStatus.REJECTED, actor, clock.instant(), comment.strip());
        audit.record(actor, "REQUEST_REJECTED", AuditService.REQUEST, request.getId(),
                actor.getUsername() + " rejected the request. Reason: " + comment.strip());
        return RequestView.of(request);
    }

    public RequestView cancel(AppUser actor, Long requestId) {
        AccessRequest request = load(requestId);
        if (!request.getRequester().getId().equals(actor.getId())) {
            throw new ActionNotAllowedException("Only the requester can cancel a request.");
        }
        if (!request.getStatus().isPending()) {
            throw new RuleViolationException("Only a pending request can be cancelled.");
        }
        request.close(RequestStatus.CANCELLED, actor, clock.instant(), null);
        audit.record(actor, "REQUEST_CANCELLED", AuditService.REQUEST, request.getId(),
                actor.getUsername() + " cancelled the request.");
        return RequestView.of(request);
    }

    @Transactional(readOnly = true)
    public List<RequestView> mine(AppUser actor) {
        return requests.findByRequesterIdOrderByCreatedAtDesc(actor.getId()).stream().map(RequestView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<RequestView> waitingFor(AppUser actor) {
        return requests.findWaitingFor(actor.getId(), RequestStatus.PENDING_MANAGER, RequestStatus.PENDING_OWNER)
                .stream().map(RequestView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<GrantView> activeGrants(AppUser actor) {
        return grants.findByUserIdAndRevokedAtIsNull(actor.getId()).stream().map(GrantView::of).toList();
    }

    private AccessRequest load(Long id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("No such request: " + id));
    }

    private Set<Long> activeEntitlements(Long userId) {
        return grants.findByUserIdAndRevokedAtIsNull(userId).stream()
                .map(g -> g.getEntitlement().getId()).collect(Collectors.toSet());
    }

    private Set<Long> heldOrPending(Long userId) {
        Set<Long> ids = new HashSet<>(activeEntitlements(userId));
        requests.findByRequesterIdAndStatusIn(userId, PENDING)
                .forEach(r -> ids.add(r.getEntitlement().getId()));
        return ids;
    }

    private List<SodRules.Rule> loadRules() {
        return sodRules.findAll().stream()
                .map(r -> new SodRules.Rule(r.getEntitlementA(), r.getEntitlementB(), r.getReason())).toList();
    }

    private List<String> describe(List<SodRules.Conflict> conflicts) {
        if (conflicts.isEmpty()) {
            return List.of();
        }
        Map<Long, Entitlement> byId = entitlements.findAll().stream()
                .collect(Collectors.toMap(Entitlement::getId, Function.identity()));
        return conflicts.stream()
                .map(c -> byId.get(c.requested()).getName() + " conflicts with " + byId.get(c.conflictingWith()).getName()
                        + ": " + c.reason())
                .toList();
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
