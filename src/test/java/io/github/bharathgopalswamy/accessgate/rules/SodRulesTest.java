package io.github.bharathgopalswamy.accessgate.rules;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SodRulesTest {

    // 4 = create payments, 5 = approve payments, 6 = edit vendor bank details
    private static final List<SodRules.Rule> RULES = List.of(
            new SodRules.Rule(4, 5, "create and approve"),
            new SodRules.Rule(5, 6, "bank details and approve"));

    @Test
    void noConflictWhenNothingRelatedIsHeld() {
        assertThat(SodRules.conflictsFor(5, Set.of(1L, 9L), RULES)).isEmpty();
    }

    @Test
    void findsConflictInEitherDirectionOfTheRule() {
        assertThat(SodRules.conflictsFor(5, Set.of(4L), RULES))
                .containsExactly(new SodRules.Conflict(5, 4, "create and approve"));
        assertThat(SodRules.conflictsFor(4, Set.of(5L), RULES))
                .containsExactly(new SodRules.Conflict(4, 5, "create and approve"));
    }

    @Test
    void reportsEveryConflict() {
        assertThat(SodRules.conflictsFor(5, Set.of(4L, 6L), RULES)).hasSize(2);
    }

    @Test
    void findsViolationsInCurrentAccess() {
        Map<Long, Set<Long>> held = Map.of(
                10L, Set.of(4L, 5L),
                11L, Set.of(4L, 6L));
        assertThat(SodRules.violations(held, RULES))
                .containsExactly(new SodRules.Violation(10L, 4, 5, "create and approve"));
    }
}
