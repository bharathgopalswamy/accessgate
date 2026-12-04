package io.github.bharathgopalswamy.accessgate.web;

import io.github.bharathgopalswamy.accessgate.service.CurrentUserService;
import io.github.bharathgopalswamy.accessgate.service.ReviewService;
import io.github.bharathgopalswamy.accessgate.service.Views.CampaignView;
import io.github.bharathgopalswamy.accessgate.service.Views.CloseSummary;
import io.github.bharathgopalswamy.accessgate.service.Views.ReviewItemView;
import io.github.bharathgopalswamy.accessgate.web.Requests.NewReview;
import io.github.bharathgopalswamy.accessgate.web.Requests.ReviewDecisionBody;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final CurrentUserService currentUser;
    private final ReviewService reviews;

    public ReviewController(CurrentUserService currentUser, ReviewService reviews) {
        this.currentUser = currentUser;
        this.reviews = reviews;
    }

    @GetMapping
    @PreAuthorize("hasRole('AUDITOR')")
    public List<CampaignView> all() {
        return reviews.all();
    }

    @PostMapping
    @PreAuthorize("hasRole('AUDITOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignView start(@Valid @RequestBody NewReview body) {
        return reviews.start(currentUser.get(), body.name());
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('AUDITOR')")
    public CloseSummary close(@PathVariable Long id) {
        return reviews.close(currentUser.get(), id);
    }

    /** Review items assigned to the signed-in person in open reviews. */
    @GetMapping("/items")
    public List<ReviewItemView> myItems() {
        return reviews.openItemsFor(currentUser.get());
    }

    @PostMapping("/items/{id}")
    public ReviewItemView decide(@PathVariable Long id, @Valid @RequestBody ReviewDecisionBody body) {
        return reviews.decide(currentUser.get(), id, body.decision(), body.comment());
    }
}
