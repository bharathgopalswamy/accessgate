package io.github.bharathgopalswamy.accessgate.rules;

import java.util.Objects;
import java.util.Optional;

/**
 * Who may approve or reject a request at each step, and where an approval moves it.
 * <ul>
 *   <li>Step 1: the requester's manager. Requesters without a manager start at step 2.</li>
 *   <li>Step 2: the owner of the system the access belongs to.</li>
 *   <li>Nobody can approve their own request.</li>
 *   <li>If the manager also owns the system, their one approval completes the request.</li>
 * </ul>
 */
public final class ApprovalRules {

    private ApprovalRules() {
    }

    /** First status of a new request. */
    public static RequestStatus initialStatus(Long requesterManagerId) {
        return requesterManagerId == null ? RequestStatus.PENDING_OWNER : RequestStatus.PENDING_MANAGER;
    }

    /**
     * Why {@code actorId} may not decide this request, or empty if they may.
     */
    public static Optional<String> refusal(RequestStatus status,
                                           long actorId,
                                           long requesterId,
                                           Long requesterManagerId,
                                           long systemOwnerId) {
        if (!status.isPending()) {
            return Optional.of("This request is " + status.name().toLowerCase().replace('_', ' ')
                    + " and can no longer be decided.");
        }
        if (actorId == requesterId) {
            return Optional.of("You can't approve or reject your own request.");
        }
        if (status == RequestStatus.PENDING_MANAGER && !Objects.equals(requesterManagerId, actorId)) {
            return Optional.of("Only the requester's manager can decide this step.");
        }
        if (status == RequestStatus.PENDING_OWNER && systemOwnerId != actorId) {
            return Optional.of("Only the system owner can decide this step.");
        }
        return Optional.empty();
    }

    /** Status after an approval at the current step. */
    public static RequestStatus afterApproval(RequestStatus status, Long requesterManagerId, long systemOwnerId) {
        if (status == RequestStatus.PENDING_MANAGER) {
            return Objects.equals(requesterManagerId, systemOwnerId) ? RequestStatus.APPROVED : RequestStatus.PENDING_OWNER;
        }
        if (status == RequestStatus.PENDING_OWNER) {
            return RequestStatus.APPROVED;
        }
        throw new IllegalStateException("Only a pending request can be approved: " + status);
    }

    /**
     * Who reviews a grant in an access review: the holder's manager, otherwise the system owner,
     * otherwise the auditor who started the review. Never the holder.
     */
    public static long reviewerFor(long holderId, Long holderManagerId, long systemOwnerId, long fallbackId) {
        if (holderManagerId != null && holderManagerId != holderId) {
            return holderManagerId;
        }
        if (systemOwnerId != holderId) {
            return systemOwnerId;
        }
        return fallbackId;
    }
}
