package io.github.bharathgopalswamy.accessgate.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccessRequestFlowTest extends IntegrationTest {

    private static final String REASON = "Needed to reconcile the monthly payables report.";

    private Map<String, Object> request(long entitlementId, LocalDate endDate) {
        var body = new java.util.HashMap<String, Object>();
        body.put("entitlementId", entitlementId);
        body.put("justification", REASON);
        body.put("endDate", endDate == null ? null : endDate.toString());
        return body;
    }

    private long submit(String user, long entitlementId, LocalDate endDate) throws Exception {
        JsonNode created = read(postAs(user, "/api/requests", request(entitlementId, endDate)).andExpect(status().isCreated()));
        return created.get("id").asLong();
    }

    @Test
    void signInIsRequired() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").with(httpBasic("avery", "wrong-password"))).andExpect(status().isUnauthorized());
        getAs("avery", "/api/me").andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Avery Clarke"))
                .andExpect(jsonPath("$.manager.username").value("morgan"));
    }

    @Test
    void twoStepApprovalGrantsAccess() throws Exception {
        // Jordan's manager is Morgan; HR Records is owned by Sam.
        long id = submit("jordan", HR_VIEW, LocalDate.now().plusDays(30));

        postAs("morgan", "/api/requests/" + id + "/approve", Map.of("comment", "Fine for the audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_OWNER"))
                .andExpect(jsonPath("$.waitingFor.username").value("sam"));

        getAs("sam", "/api/approvals").andExpect(jsonPath("$[?(@.id == " + id + ")]").exists());

        postAs("sam", "/api/requests/" + id + "/approve", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.managerApprovedBy.username").value("morgan"))
                .andExpect(jsonPath("$.ownerApprovedBy.username").value("sam"));

        getAs("jordan", "/api/grants/mine")
                .andExpect(jsonPath("$[?(@.entitlement.code == 'HR.VIEW')]").exists());

        JsonNode trail = read(getAs("casey", "/api/audit/request/" + id));
        assertThat(trail.findValuesAsText("action"))
                .containsExactly("REQUEST_SUBMITTED", "REQUEST_APPROVED", "REQUEST_APPROVED");
    }

    @Test
    void managerWhoOwnsTheSystemApprovesOnce() throws Exception {
        // Morgan is Avery's manager and owns the Reporting Portal.
        long id = submit("avery", REPORTS_EXPORT, LocalDate.now().plusDays(60));
        postAs("morgan", "/api/requests/" + id + "/approve", null)
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.ownerApprovedBy.username").value("morgan"));
    }

    @Test
    void onlyTheRightPersonCanDecide() throws Exception {
        long id = submit("jordan", HR_VIEW, LocalDate.now().plusDays(30));

        postAs("riley", "/api/requests/" + id + "/approve", null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Only the requester's manager can decide this step."));
        postAs("sam", "/api/requests/" + id + "/approve", null).andExpect(status().isForbidden());
        postAs("jordan", "/api/requests/" + id + "/approve", null).andExpect(status().isForbidden());
    }

    @Test
    void nobodyApprovesTheirOwnRequest() throws Exception {
        // Sam has no manager and owns HR Records, so the request waits for Sam: who may not approve it.
        long id = submit("sam", HR_VIEW, LocalDate.now().plusDays(30));
        postAs("sam", "/api/requests/" + id + "/approve", null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You can't approve or reject your own request."));
    }

    @Test
    void conflictingAccessIsBlocked() throws Exception {
        // Avery can already edit claims, so approving claim payouts would break segregation of duties.
        postAs("avery", "/api/requests", request(CLAIMS_APPROVE, LocalDate.now().plusDays(30)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.problems[0]").value(org.hamcrest.Matchers.containsString(
                        "Approve claim payouts conflicts with Edit claims")));

        // Jordan creates payments, so cannot also approve them.
        postAs("jordan", "/api/requests", request(PAY_APPROVE, LocalDate.now().plusDays(30)))
                .andExpect(status().isConflict());
    }

    @Test
    void conflictWithAPendingRequestIsBlockedToo() throws Exception {
        // Morgan has a pending request to create payments, so asking to approve payments must be blocked too.
        submit("morgan", PAY_CREATE, LocalDate.now().plusDays(30));
        postAs("morgan", "/api/requests", request(PAY_APPROVE, LocalDate.now().plusDays(30)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidRequestsListEveryProblem() throws Exception {
        var body = new java.util.HashMap<String, Object>();
        body.put("entitlementId", CLAIMS_APPROVE);
        body.put("justification", "need");
        postAs("jordan", "/api/requests", body)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problems.length()").value(2));

        postAs("avery", "/api/requests", request(CLAIMS_VIEW, null))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problems[0]").value("You already have this access."));

        postAs("avery", "/api/requests", request(999, null)).andExpect(status().isNotFound());
    }

    @Test
    void rejectionNeedsAReason() throws Exception {
        long id = submit("jordan", HR_VIEW, LocalDate.now().plusDays(30));
        postAs("morgan", "/api/requests/" + id + "/reject", null).andExpect(status().isUnprocessableEntity());
        postAs("morgan", "/api/requests/" + id + "/reject", Map.of("comment", "Use the HR team's report instead."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.closeComment").value("Use the HR team's report instead."));
        postAs("morgan", "/api/requests/" + id + "/approve", null).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheRequesterCanCancel() throws Exception {
        long id = submit("jordan", HR_VIEW, LocalDate.now().plusDays(30));
        postAs("avery", "/api/requests/" + id + "/cancel", null).andExpect(status().isForbidden());
        postAs("jordan", "/api/requests/" + id + "/cancel", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        postAs("jordan", "/api/requests/" + id + "/cancel", null).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void approvalsListShowsOnlyRequestsWaitingForMe() throws Exception {
        // Demo data: two requests wait for Morgan as manager.
        getAs("morgan", "/api/approvals").andExpect(jsonPath("$.length()").value(2));
        getAs("sam", "/api/approvals").andExpect(jsonPath("$.length()").value(0));
        getAs("avery", "/api/requests/mine").andExpect(jsonPath("$[0].waitingFor.username").value("morgan"));
    }
}
