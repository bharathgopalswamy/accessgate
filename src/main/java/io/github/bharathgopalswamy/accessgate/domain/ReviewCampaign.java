package io.github.bharathgopalswamy.accessgate.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** A periodic access review: reviewers confirm or remove each active grant. */
@Entity
@Table(name = "review_campaign")
public class ReviewCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "started_by")
    private AppUser startedBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected ReviewCampaign() {
    }

    public ReviewCampaign(String name, AppUser startedBy, Instant startedAt) {
        this.name = name;
        this.startedBy = startedBy;
        this.startedAt = startedAt;
    }

    public void close(Instant at) { this.closedAt = at; }
    public boolean isOpen() { return closedAt == null; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public AppUser getStartedBy() { return startedBy; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getClosedAt() { return closedAt; }
}
