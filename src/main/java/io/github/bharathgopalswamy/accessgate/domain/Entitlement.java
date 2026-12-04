package io.github.bharathgopalswamy.accessgate.domain;

import io.github.bharathgopalswamy.accessgate.rules.RiskLevel;
import jakarta.persistence.*;

/** One permission within a system, such as "Approve payments" in Payments. */
@Entity
@Table(name = "entitlement")
public class Entitlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "system_id")
    private AppSystem system;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false)
    private RiskLevel riskLevel;

    protected Entitlement() {
    }

    public Long getId() { return id; }
    public AppSystem getSystem() { return system; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public RiskLevel getRiskLevel() { return riskLevel; }
}
