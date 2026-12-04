package io.github.bharathgopalswamy.accessgate.rules;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequestRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);
    private static final String REASON = "Needed for the monthly payables report.";

    private static List<String> check(RiskLevel risk, LocalDate end) {
        return RequestRules.validateNewRequest(risk, TODAY, end, false, false, REASON);
    }

    @Test
    void validRequestHasNoProblems() {
        assertThat(check(RiskLevel.LOW, null)).isEmpty();
        assertThat(check(RiskLevel.MEDIUM, TODAY.plusDays(365))).isEmpty();
        assertThat(check(RiskLevel.HIGH, TODAY.plusDays(90))).isEmpty();
    }

    @Test
    void highRiskNeedsAnEndDate() {
        assertThat(check(RiskLevel.HIGH, null)).singleElement().asString().contains("High-risk access needs an end date");
    }

    @Test
    void highRiskIsLimitedTo90Days() {
        assertThat(check(RiskLevel.HIGH, TODAY.plusDays(91))).singleElement().asString().contains("at most 90 days");
    }

    @Test
    void anyAccessIsLimitedToAYear() {
        assertThat(check(RiskLevel.LOW, TODAY.plusDays(366))).singleElement().asString().contains("at most 365 days");
    }

    @Test
    void endDateMustBeInTheFuture() {
        assertThat(check(RiskLevel.LOW, TODAY)).singleElement().asString().contains("after today");
        assertThat(check(RiskLevel.LOW, TODAY.minusDays(3))).singleElement().asString().contains("after today");
    }

    @Test
    void justificationMustBeMeaningful() {
        assertThat(RequestRules.validateNewRequest(RiskLevel.LOW, TODAY, null, false, false, "  need it   "))
                .singleElement().asString().contains("business reason");
        assertThat(RequestRules.validateNewRequest(RiskLevel.LOW, TODAY, null, false, false, null)).hasSize(1);
    }

    @Test
    void reportsEveryProblemAtOnce() {
        List<String> problems = RequestRules.validateNewRequest(RiskLevel.HIGH, TODAY, null, true, true, "x");
        assertThat(problems).hasSize(4);
    }

    @Test
    void accessRunsThroughItsEndDate() {
        assertThat(RequestRules.isExpired(TODAY, TODAY)).isFalse();
        assertThat(RequestRules.isExpired(TODAY.minusDays(1), TODAY)).isTrue();
        assertThat(RequestRules.isExpired(null, TODAY)).isFalse();
    }
}
