package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import io.github.bharathgopalswamy.accessgate.domain.ReviewCampaign;
import io.github.bharathgopalswamy.accessgate.domain.ReviewItem;
import io.github.bharathgopalswamy.accessgate.repo.AccessGrantRepository;
import io.github.bharathgopalswamy.accessgate.repo.AppUserRepository;
import io.github.bharathgopalswamy.accessgate.repo.ReviewCampaignRepository;
import io.github.bharathgopalswamy.accessgate.repo.ReviewItemRepository;
import io.github.bharathgopalswamy.accessgate.rules.ApprovalRules;
import io.github.bharathgopalswamy.accessgate.rules.ReviewDecision;
import io.github.bharathgopalswamy.accessgate.service.Views.CampaignView;
import io.github.bharathgopalswamy.accessgate.service.Views.CloseSummary;
import io.github.bharathgopalswamy.accessgate.service.Views.Person;
import io.github.bharathgopalswamy.accessgate.service.Views.ReviewItemView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Access reviews: an auditor starts a review of all active access, each grant goes to a reviewer
 * (normally the holder's manager), and closing the review removes everything marked "remove".
 */
@Service
@Transactional
public class ReviewService {

    static final int MIN_NAME_LENGTH = 3;

    private final ReviewCampaignRepository campaigns;
    private final ReviewItemRepository items;
    private final AccessGrantRepository grants;
    private final AppUserRepository users;
    private final AuditService audit;
    private final Clock clock;

    public ReviewService(ReviewCampaignRepository campaigns, ReviewItemRepository items, AccessGrantRepository grants,
                         AppUserRepository users, AuditService audit, Clock clock) {
        this.campaigns = campaigns;
        this.items = items;
        this.grants = grants;
        this.users = users;
        this.audit = audit;
        this.clock = clock;
    }

    public CampaignView start(AppUser auditor, String name) {
        if (name == null || name.strip().length() < MIN_NAME_LENGTH) {
            throw new RuleViolationException("Give the review a name, for example \"Q1 2027 access review\".");
        }
        ReviewCampaign campaign = campaigns.save(new ReviewCampaign(name.strip(), auditor, clock.instant()));
        List<AccessGrant> active = grants.findAllActiveWithDetails();
        for (AccessGrant grant : active) {
            AppUser holder = grant.getUser();
            long reviewerId = ApprovalRules.reviewerFor(holder.getId(), holder.getManagerId(),
                    grant.getEntitlement().getSystem().getOwner().getId(), auditor.getId());
            items.save(new ReviewItem(campaign, grant, users.getReferenceById(reviewerId)));
        }
        audit.record(auditor, "REVIEW_STARTED", AuditService.REVIEW, campaign.getId(),
                auditor.getUsername() + " started \"" + campaign.getName() + "\" covering " + active.size() + " grants.");
        return view(campaign);
    }

    public ReviewItemView decide(AppUser reviewer, Long itemId, ReviewDecision decision, String comment) {
        ReviewItem item = items.findById(itemId).orElseThrow(() -> new NotFoundException("No such review item: " + itemId));
        if (!item.getReviewer().getId().equals(reviewer.getId())) {
            throw new ActionNotAllowedException("This item is assigned to another reviewer.");
        }
        if (!item.getCampaign().isOpen()) {
            throw new RuleViolationException("This review is closed.");
        }
        if (decision == null) {
            throw new RuleViolationException("Choose keep or remove.");
        }
        if (decision == ReviewDecision.REVOKE && (comment == null || comment.isBlank())) {
            throw new RuleViolationException("Say why the access should be removed.");
        }
        String clean = comment == null || comment.isBlank() ? null : comment.strip();
        item.decide(decision, clean, clock.instant());
        AccessGrant grant = item.getGrant();
        audit.record(reviewer, "REVIEW_DECISION", AuditService.REVIEW_ITEM, item.getId(),
                reviewer.getUsername() + " marked " + grant.getUser().getUsername() + "'s "
                        + grant.getEntitlement().getCode() + " as " + (decision == ReviewDecision.KEEP ? "keep" : "remove")
                        + (clean == null ? "" : ". Comment: " + clean));
        return ReviewItemView.of(item);
    }

    public CloseSummary close(AppUser auditor, Long campaignId) {
        ReviewCampaign campaign = campaigns.findById(campaignId)
                .orElseThrow(() -> new NotFoundException("No such review: " + campaignId));
        if (!campaign.isOpen()) {
            throw new RuleViolationException("This review is already closed.");
        }
        Instant now = clock.instant();
        int kept = 0;
        int revoked = 0;
        int undecided = 0;
        for (ReviewItem item : items.findByCampaignIdOrderById(campaignId)) {
            if (item.getDecision() == null) {
                undecided++;
            } else if (item.getDecision() == ReviewDecision.KEEP) {
                kept++;
            } else {
                revoked++;
                AccessGrant grant = item.getGrant();
                if (grant.isActive()) {
                    grant.revoke(now, "Removed in access review \"" + campaign.getName() + "\"");
                    audit.record(auditor, "ACCESS_REVOKED", AuditService.GRANT, grant.getId(),
                            grant.getUser().getUsername() + " lost " + grant.getEntitlement().getCode()
                                    + " after review \"" + campaign.getName() + "\".");
                }
            }
        }
        campaign.close(now);
        audit.record(auditor, "REVIEW_CLOSED", AuditService.REVIEW, campaign.getId(),
                "Closed with " + kept + " kept, " + revoked + " removed, " + undecided + " not reviewed.");
        return new CloseSummary(campaign.getId(), kept, revoked, undecided);
    }

    @Transactional(readOnly = true)
    public List<ReviewItemView> openItemsFor(AppUser reviewer) {
        return items.findByReviewerIdAndCampaignClosedAtIsNullOrderById(reviewer.getId()).stream()
                .map(ReviewItemView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<CampaignView> all() {
        return campaigns.findAllByOrderByStartedAtDesc().stream().map(this::view).toList();
    }

    private CampaignView view(ReviewCampaign c) {
        List<ReviewItem> list = items.findByCampaignIdOrderById(c.getId());
        int kept = (int) list.stream().filter(i -> i.getDecision() == ReviewDecision.KEEP).count();
        int revoked = (int) list.stream().filter(i -> i.getDecision() == ReviewDecision.REVOKE).count();
        return new CampaignView(c.getId(), c.getName(), Person.of(c.getStartedBy()), c.getStartedAt(), c.getClosedAt(),
                list.size(), kept, revoked, list.size() - kept - revoked);
    }
}
