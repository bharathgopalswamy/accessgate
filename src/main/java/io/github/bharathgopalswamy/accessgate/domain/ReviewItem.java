package io.github.bharathgopalswamy.accessgate.domain;

import io.github.bharathgopalswamy.accessgate.rules.ReviewDecision;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "review_item")
public class ReviewItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id")
    private ReviewCampaign campaign;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grant_id")
    private AccessGrant grant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private AppUser reviewer;

    @Enumerated(EnumType.STRING)
    private ReviewDecision decision;

    private String comment;

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected ReviewItem() {
    }

    public ReviewItem(ReviewCampaign campaign, AccessGrant grant, AppUser reviewer) {
        this.campaign = campaign;
        this.grant = grant;
        this.reviewer = reviewer;
    }

    public void decide(ReviewDecision decision, String comment, Instant at) {
        this.decision = decision;
        this.comment = comment;
        this.decidedAt = at;
    }

    public Long getId() { return id; }
    public ReviewCampaign getCampaign() { return campaign; }
    public AccessGrant getGrant() { return grant; }
    public AppUser getReviewer() { return reviewer; }
    public ReviewDecision getDecision() { return decision; }
    public String getComment() { return comment; }
    public Instant getDecidedAt() { return decidedAt; }
}
