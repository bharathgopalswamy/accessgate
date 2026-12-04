package io.github.bharathgopalswamy.accessgate.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

/** Access a person actually holds. Revoked grants are kept for the record. */
@Entity
@Table(name = "access_grant")
public class AccessGrant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entitlement_id")
    private Entitlement entitlement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private AccessRequest request;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoke_reason")
    private String revokeReason;

    protected AccessGrant() {
    }

    public AccessGrant(AppUser user, Entitlement entitlement, AccessRequest request, Instant grantedAt, LocalDate endDate) {
        this.user = user;
        this.entitlement = entitlement;
        this.request = request;
        this.grantedAt = grantedAt;
        this.endDate = endDate;
    }

    public void revoke(Instant at, String reason) {
        this.revokedAt = at;
        this.revokeReason = reason;
    }

    public boolean isActive() { return revokedAt == null; }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public Entitlement getEntitlement() { return entitlement; }
    public AccessRequest getRequest() { return request; }
    public Instant getGrantedAt() { return grantedAt; }
    public LocalDate getEndDate() { return endDate; }
    public Instant getRevokedAt() { return revokedAt; }
    public String getRevokeReason() { return revokeReason; }
}
