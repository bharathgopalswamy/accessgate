package io.github.bharathgopalswamy.accessgate.rules;

import org.junit.jupiter.api.Test;

import static io.github.bharathgopalswamy.accessgate.rules.RequestStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class ApprovalRulesTest {

    private static final long REQUESTER = 4;
    private static final long MANAGER = 1;
    private static final long OWNER = 2;

    @Test
    void requestStartsWithTheManagerOrGoesStraightToTheOwner() {
        assertThat(ApprovalRules.initialStatus(MANAGER)).isEqualTo(PENDING_MANAGER);
        assertThat(ApprovalRules.initialStatus(null)).isEqualTo(PENDING_OWNER);
    }

    @Test
    void managerDecidesTheFirstStep() {
        assertThat(ApprovalRules.refusal(PENDING_MANAGER, MANAGER, REQUESTER, MANAGER, OWNER)).isEmpty();
        assertThat(ApprovalRules.refusal(PENDING_MANAGER, OWNER, REQUESTER, MANAGER, OWNER))
                .hasValueSatisfying(r -> assertThat(r).contains("requester's manager"));
    }

    @Test
    void ownerDecidesTheSecondStep() {
        assertThat(ApprovalRules.refusal(PENDING_OWNER, OWNER, REQUESTER, MANAGER, OWNER)).isEmpty();
        assertThat(ApprovalRules.refusal(PENDING_OWNER, MANAGER, REQUESTER, MANAGER, OWNER))
                .hasValueSatisfying(r -> assertThat(r).contains("system owner"));
    }

    @Test
    void nobodyApprovesTheirOwnRequest() {
        // The requester owns the system and has no manager: still not allowed.
        assertThat(ApprovalRules.refusal(PENDING_OWNER, REQUESTER, REQUESTER, null, REQUESTER))
                .hasValueSatisfying(r -> assertThat(r).contains("your own request"));
    }

    @Test
    void finishedRequestsCannotBeDecided() {
        for (RequestStatus done : new RequestStatus[]{APPROVED, REJECTED, CANCELLED}) {
            assertThat(ApprovalRules.refusal(done, OWNER, REQUESTER, MANAGER, OWNER)).isPresent();
        }
    }

    @Test
    void approvalMovesThroughBothSteps() {
        assertThat(ApprovalRules.afterApproval(PENDING_MANAGER, MANAGER, OWNER)).isEqualTo(PENDING_OWNER);
        assertThat(ApprovalRules.afterApproval(PENDING_OWNER, MANAGER, OWNER)).isEqualTo(APPROVED);
    }

    @Test
    void managerWhoOwnsTheSystemApprovesOnce() {
        assertThat(ApprovalRules.afterApproval(PENDING_MANAGER, MANAGER, MANAGER)).isEqualTo(APPROVED);
    }

    @Test
    void reviewerIsTheManagerThenTheOwnerButNeverTheHolder() {
        assertThat(ApprovalRules.reviewerFor(REQUESTER, MANAGER, OWNER, 99)).isEqualTo(MANAGER);
        assertThat(ApprovalRules.reviewerFor(REQUESTER, null, OWNER, 99)).isEqualTo(OWNER);
        assertThat(ApprovalRules.reviewerFor(OWNER, null, OWNER, 99)).isEqualTo(99);
    }
}
