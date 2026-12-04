package io.github.bharathgopalswamy.accessgate.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Segregation of duties (SoD): pairs of entitlements that one person must not hold together,
 * for example "create payments" and "approve payments".
 */
public final class SodRules {

    /** A rule: entitlements {@code a} and {@code b} conflict, for the given reason. */
    public record Rule(long a, long b, String reason) {
        public boolean involves(long entitlementId) {
            return a == entitlementId || b == entitlementId;
        }

        public long other(long entitlementId) {
            return a == entitlementId ? b : a;
        }
    }

    /** A conflict between a requested entitlement and one the person already has (or has asked for). */
    public record Conflict(long requested, long conflictingWith, String reason) {
    }

    /** A conflict found in access people already hold. */
    public record Violation(long userId, long entitlementA, long entitlementB, String reason) {
    }

    private SodRules() {
    }

    /**
     * Conflicts that would arise if the person received {@code requested}.
     *
     * @param heldOrPending entitlements the person holds now or has a pending request for
     */
    public static List<Conflict> conflictsFor(long requested, Set<Long> heldOrPending, Collection<Rule> rules) {
        List<Conflict> conflicts = new ArrayList<>();
        for (Rule rule : rules) {
            if (rule.involves(requested)) {
                long other = rule.other(requested);
                if (other != requested && heldOrPending.contains(other)) {
                    conflicts.add(new Conflict(requested, other, rule.reason()));
                }
            }
        }
        return conflicts;
    }

    /** Conflicts in current access, for the audit report (for example after a new rule is added). */
    public static List<Violation> violations(Map<Long, Set<Long>> entitlementsByUser, Collection<Rule> rules) {
        List<Violation> found = new ArrayList<>();
        entitlementsByUser.forEach((userId, held) -> {
            for (Rule rule : rules) {
                if (held.contains(rule.a()) && held.contains(rule.b())) {
                    found.add(new Violation(userId, rule.a(), rule.b(), rule.reason()));
                }
            }
        });
        return found;
    }
}
