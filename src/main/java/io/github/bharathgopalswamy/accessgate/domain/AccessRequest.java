package io.github.bharathgopalswamy.accessgate.domain;

import io.github.bharathgopalswamy.accessgate.rules.RequestStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "access_request")
public class AccessRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id")
    private AppUser requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entitlement_id")
    private Entitlement entitlement;

    @Column(nullable = false)
    private String justification;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_approved_by")
    private AppUser managerApprovedBy;

    @Column(name = "manager_approved_at")
    private Instant managerApprovedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_approved_by")
    private AppUser ownerApprovedBy;

    @Column(name = "owner_approved_at")
    private Instant ownerApprovedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by")
    private AppUser closedBy;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "close_comment")
    private String closeComment;

    protected AccessRequest() {
    }

    public AccessRequest(AppUser requester, Entitlement entitlement, String justification, LocalDate endDate,
                         RequestStatus status, Instant createdAt) {
        this.requester = requester;
        this.entitlement = entitlement;
        this.justification = justification;
        this.endDate = endDate;
        this.status = status;
        this.createdAt = createdAt;
    }

    /** Records an approval at the current step and moves to {@code next}. */
    public void approve(AppUser approver, Instant at, RequestStatus next) {
        if (status == RequestStatus.PENDING_MANAGER) {
            managerApprovedBy = approver;
            managerApprovedAt = at;
        } else {
            ownerApprovedBy = approver;
            ownerApprovedAt = at;
        }
        if (next == RequestStatus.APPROVED) {
            if (ownerApprovedBy == null) {
                // The manager also owns the system: their one approval covers both steps.
                ownerApprovedBy = approver;
                ownerApprovedAt = at;
            }
            closedBy = approver;
            closedAt = at;
        }
        status = next;
    }

    public void close(RequestStatus finalStatus, AppUser by, Instant at, String comment) {
        status = finalStatus;
        closedBy = by;
        closedAt = at;
        closeComment = comment;
    }

    public Long getId() { return id; }
    public AppUser getRequester() { return requester; }
    public Entitlement getEntitlement() { return entitlement; }
    public String getJustification() { return justification; }
    public LocalDate getEndDate() { return endDate; }
    public RequestStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public AppUser getManagerApprovedBy() { return managerApprovedBy; }
    public Instant getManagerApprovedAt() { return managerApprovedAt; }
    public AppUser getOwnerApprovedBy() { return ownerApprovedBy; }
    public Instant getOwnerApprovedAt() { return ownerApprovedAt; }
    public AppUser getClosedBy() { return closedBy; }
    public Instant getClosedAt() { return closedAt; }
    public String getCloseComment() { return closeComment; }
}
