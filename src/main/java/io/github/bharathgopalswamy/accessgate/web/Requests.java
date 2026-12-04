package io.github.bharathgopalswamy.accessgate.web;

import io.github.bharathgopalswamy.accessgate.rules.ReviewDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Request bodies accepted by the API. */
public final class Requests {

    private Requests() {
    }

    public record NewAccessRequest(@NotNull Long entitlementId,
                                   @Size(max = 1000) String justification,
                                   LocalDate endDate) {
    }

    public record DecisionComment(@Size(max = 500) String comment) {
    }

    public record NewReview(@Size(max = 100) String name) {
    }

    public record ReviewDecisionBody(ReviewDecision decision, @Size(max = 500) String comment) {
    }
}
