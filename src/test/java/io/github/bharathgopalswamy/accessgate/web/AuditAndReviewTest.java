package io.github.bharathgopalswamy.accessgate.web;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import io.github.bharathgopalswamy.accessgate.repo.AccessGrantRepository;
import io.github.bharathgopalswamy.accessgate.repo.AppUserRepository;
import io.github.bharathgopalswamy.accessgate.repo.EntitlementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuditAndReviewTest extends IntegrationTest {

    @Autowired
    AccessGrantRepository grants;
    @Autowired
    AppUserRepository users;
    @Autowired
    EntitlementRepository entitlements;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void auditPagesAreForAuditorsOnly() throws Exception {
        getAs("avery", "/api/audit").andExpect(status().isForbidden());
        getAs("morgan", "/api/reports/active-access.csv").andExpect(status().isForbidden());
        postAs("avery", "/api/reviews", Map.of("name", "Sneaky review")).andExpect(status().isForbidden());
        getAs("casey", "/api/audit").andExpect(status().isOk());
    }

    @Test
    void activeAccessReportIsACsvFile() throws Exception {
        getAs("casey", "/api/reports/active-access.csv")
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(org.hamcrest.Matchers.startsWith("Username,Name,Job title,System")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("avery,Avery Clarke,Claims Analyst")));
    }

    @Test
    void demoDataHasNoConflictingAccess() throws Exception {
        getAs("casey", "/api/reports/sod-violations").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void expiredAccessIsRemoved() throws Exception {
        var jordan = users.findByUsername("jordan").orElseThrow();
        AccessGrant old = grants.save(new AccessGrant(jordan, entitlements.findById(HR_VIEW).orElseThrow(), null,
                Instant.now(), LocalDate.now().minusDays(2)));

        postAs("casey", "/api/admin/expire-now", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expired").value(1));

        assertThat(grants.findById(old.getId()).orElseThrow().getRevokedAt()).isNotNull();
        JsonNode trail = read(getAs("casey", "/api/audit/grant/" + old.getId()));
        assertThat(trail.findValuesAsText("action")).containsExactly("ACCESS_EXPIRED");
    }

    @Test
    void accessReviewRemovesWhatReviewersMarked() throws Exception {
        JsonNode review = read(postAs("casey", "/api/reviews", Map.of("name", "Q4 2026 access review"))
                .andExpect(status().isCreated()));
        long reviewId = review.get("id").asLong();
        assertThat(review.get("items").asInt()).isEqualTo(11); // every active demo grant

        // Morgan reviews Avery's access as her manager.
        JsonNode items = read(getAs("morgan", "/api/reviews/items"));
        long claimsEditItem = -1;
        for (JsonNode item : items) {
            if (item.at("/grant/holder/username").asText().equals("avery")
                    && item.at("/grant/entitlement/code").asText().equals("CLAIMS.EDIT")) {
                claimsEditItem = item.get("id").asLong();
            }
        }
        assertThat(claimsEditItem).isPositive();

        // Removing needs a reason, and only the assigned reviewer can decide.
        postAs("morgan", "/api/reviews/items/" + claimsEditItem, Map.of("decision", "REVOKE"))
                .andExpect(status().isUnprocessableEntity());
        postAs("sam", "/api/reviews/items/" + claimsEditItem, Map.of("decision", "KEEP"))
                .andExpect(status().isForbidden());
        postAs("morgan", "/api/reviews/items/" + claimsEditItem,
                Map.of("decision", "REVOKE", "comment", "Moved to the intake team"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("REVOKE"));

        postAs("casey", "/api/reviews/" + reviewId + "/close", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revoked").value(1))
                .andExpect(jsonPath("$.undecided").value(10));

        getAs("avery", "/api/grants/mine")
                .andExpect(jsonPath("$[?(@.entitlement.code == 'CLAIMS.EDIT')]").doesNotExist());
        postAs("casey", "/api/reviews/" + reviewId + "/close", null).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void holderIsNeverTheirOwnReviewer() throws Exception {
        read(postAs("casey", "/api/reviews", Map.of("name", "Self-review check")).andExpect(status().isCreated()));
        // Morgan has no manager and owns the Reporting Portal, so Morgan's own access goes to the auditor.
        JsonNode morgansItems = read(getAs("morgan", "/api/reviews/items"));
        for (JsonNode item : morgansItems) {
            assertThat(item.at("/grant/holder/username").asText()).isNotEqualTo("morgan");
        }
        JsonNode caseysItems = read(getAs("casey", "/api/reviews/items"));
        assertThat(caseysItems.findValuesAsText("username")).contains("morgan");
    }

    @Test
    void auditTrailCannotBeChanged() {
        assertThatThrownBy(() -> jdbc.update("update audit_event set details = 'edited'"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
    }
}
