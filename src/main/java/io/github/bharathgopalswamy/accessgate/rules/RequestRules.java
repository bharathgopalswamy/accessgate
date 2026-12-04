package io.github.bharathgopalswamy.accessgate.rules;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks a new access request before it is saved. Pure function: no database, no clock of its own.
 * Every problem is returned, so the requester can fix them all at once.
 */
public final class RequestRules {

    /** Longest access period anyone can ask for. */
    public static final int MAX_DAYS = 365;
    /** High-risk access must always be temporary and short. */
    public static final int HIGH_RISK_MAX_DAYS = 90;
    public static final int MIN_JUSTIFICATION_LENGTH = 15;

    private RequestRules() {
    }

    public static List<String> validateNewRequest(RiskLevel risk,
                                                  LocalDate today,
                                                  LocalDate endDate,
                                                  boolean alreadyHeld,
                                                  boolean alreadyPending,
                                                  String justification) {
        List<String> problems = new ArrayList<>();

        if (alreadyHeld) {
            problems.add("You already have this access.");
        }
        if (alreadyPending) {
            problems.add("You already have a pending request for this access.");
        }
        if (justification == null || justification.strip().length() < MIN_JUSTIFICATION_LENGTH) {
            problems.add("Give a business reason of at least " + MIN_JUSTIFICATION_LENGTH + " characters.");
        }

        if (endDate == null) {
            if (risk == RiskLevel.HIGH) {
                problems.add("High-risk access needs an end date within " + HIGH_RISK_MAX_DAYS + " days.");
            }
        } else {
            long days = ChronoUnit.DAYS.between(today, endDate);
            if (days < 1) {
                problems.add("The end date must be after today.");
            } else if (risk == RiskLevel.HIGH && days > HIGH_RISK_MAX_DAYS) {
                problems.add("High-risk access can be granted for at most " + HIGH_RISK_MAX_DAYS + " days.");
            } else if (days > MAX_DAYS) {
                problems.add("Access can be granted for at most " + MAX_DAYS + " days.");
            }
        }
        return problems;
    }

    /** Access runs through its end date and is removed the day after. */
    public static boolean isExpired(LocalDate endDate, LocalDate today) {
        return endDate != null && today.isAfter(endDate);
    }
}
