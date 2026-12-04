package io.github.bharathgopalswamy.accessgate.rules;

/** How sensitive an entitlement is. Higher risk means a shorter maximum access period. */
public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH
}
