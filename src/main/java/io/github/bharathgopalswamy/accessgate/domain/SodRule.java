package io.github.bharathgopalswamy.accessgate.domain;

import jakarta.persistence.*;

/** Two entitlements one person must not hold together. */
@Entity
@Table(name = "sod_rule")
public class SodRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entitlement_a", nullable = false)
    private Long entitlementA;

    @Column(name = "entitlement_b", nullable = false)
    private Long entitlementB;

    @Column(nullable = false)
    private String reason;

    protected SodRule() {
    }

    public Long getId() { return id; }
    public Long getEntitlementA() { return entitlementA; }
    public Long getEntitlementB() { return entitlementB; }
    public String getReason() { return reason; }
}
