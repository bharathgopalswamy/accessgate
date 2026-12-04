package io.github.bharathgopalswamy.accessgate.web;

import io.github.bharathgopalswamy.accessgate.service.AccessRequestService;
import io.github.bharathgopalswamy.accessgate.service.CatalogService;
import io.github.bharathgopalswamy.accessgate.service.CurrentUserService;
import io.github.bharathgopalswamy.accessgate.service.ReportService;
import io.github.bharathgopalswamy.accessgate.service.Views.EntitlementView;
import io.github.bharathgopalswamy.accessgate.service.Views.GrantView;
import io.github.bharathgopalswamy.accessgate.service.Views.Me;
import io.github.bharathgopalswamy.accessgate.service.Views.RequestView;
import io.github.bharathgopalswamy.accessgate.service.Views.SodRuleView;
import io.github.bharathgopalswamy.accessgate.web.Requests.DecisionComment;
import io.github.bharathgopalswamy.accessgate.web.Requests.NewAccessRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Everything a signed-in person can do with their own access and the requests waiting for them. */
@RestController
@RequestMapping("/api")
public class AccessController {

    private final CurrentUserService currentUser;
    private final CatalogService catalog;
    private final AccessRequestService requests;
    private final ReportService reports;

    public AccessController(CurrentUserService currentUser, CatalogService catalog, AccessRequestService requests,
                            ReportService reports) {
        this.currentUser = currentUser;
        this.catalog = catalog;
        this.requests = requests;
        this.reports = reports;
    }

    @GetMapping("/me")
    public Me me() {
        return catalog.me(currentUser.get());
    }

    @GetMapping("/catalog")
    public List<EntitlementView> catalog() {
        return catalog.catalog();
    }

    @GetMapping("/sod-rules")
    public List<SodRuleView> sodRules() {
        return reports.sodRules();
    }

    @GetMapping("/grants/mine")
    public List<GrantView> myGrants() {
        return requests.activeGrants(currentUser.get());
    }

    @GetMapping("/requests/mine")
    public List<RequestView> myRequests() {
        return requests.mine(currentUser.get());
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public RequestView submit(@Valid @RequestBody NewAccessRequest body) {
        return requests.submit(currentUser.get(), body.entitlementId(), body.justification(), body.endDate());
    }

    @GetMapping("/approvals")
    public List<RequestView> waitingForMe() {
        return requests.waitingFor(currentUser.get());
    }

    @PostMapping("/requests/{id}/approve")
    public RequestView approve(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionComment body) {
        return requests.approve(currentUser.get(), id, body == null ? null : body.comment());
    }

    @PostMapping("/requests/{id}/reject")
    public RequestView reject(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionComment body) {
        return requests.reject(currentUser.get(), id, body == null ? null : body.comment());
    }

    @PostMapping("/requests/{id}/cancel")
    public RequestView cancel(@PathVariable Long id) {
        return requests.cancel(currentUser.get(), id);
    }
}
