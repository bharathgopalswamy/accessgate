package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import io.github.bharathgopalswamy.accessgate.domain.AuditEvent;
import io.github.bharathgopalswamy.accessgate.domain.Entitlement;
import io.github.bharathgopalswamy.accessgate.repo.AccessGrantRepository;
import io.github.bharathgopalswamy.accessgate.repo.AppUserRepository;
import io.github.bharathgopalswamy.accessgate.repo.AuditEventRepository;
import io.github.bharathgopalswamy.accessgate.repo.EntitlementRepository;
import io.github.bharathgopalswamy.accessgate.repo.SodRuleRepository;
import io.github.bharathgopalswamy.accessgate.rules.SodRules;
import io.github.bharathgopalswamy.accessgate.service.Views.AuditView;
import io.github.bharathgopalswamy.accessgate.service.Views.Person;
import io.github.bharathgopalswamy.accessgate.service.Views.SodRuleView;
import io.github.bharathgopalswamy.accessgate.service.Views.SodViolationView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reports for auditors: who has what, conflicting access, and the audit trail. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final AccessGrantRepository grants;
    private final EntitlementRepository entitlements;
    private final SodRuleRepository sodRules;
    private final AuditEventRepository auditEvents;
    private final AppUserRepository users;

    public ReportService(AccessGrantRepository grants, EntitlementRepository entitlements, SodRuleRepository sodRules,
                         AuditEventRepository auditEvents, AppUserRepository users) {
        this.grants = grants;
        this.entitlements = entitlements;
        this.sodRules = sodRules;
        this.auditEvents = auditEvents;
        this.users = users;
    }

    public String activeAccessCsv() {
        StringBuilder out = new StringBuilder(Csv.row(List.of("Username", "Name", "Job title", "System", "Access code",
                "Access", "Risk", "Granted at", "End date", "Request id")));
        for (AccessGrant g : grants.findAllActiveWithDetails()) {
            Entitlement e = g.getEntitlement();
            out.append(Csv.row(java.util.Arrays.asList(g.getUser().getUsername(), g.getUser().getDisplayName(),
                    g.getUser().getJobTitle(), e.getSystem().getName(), e.getCode(), e.getName(), e.getRiskLevel(),
                    g.getGrantedAt(), g.getEndDate(), g.getRequest() == null ? null : g.getRequest().getId())));
        }
        return out.toString();
    }

    public String auditCsv() {
        StringBuilder out = new StringBuilder(Csv.row(List.of("Id", "Time (UTC)", "Actor", "Action", "Record type",
                "Record id", "Details")));
        for (AuditEvent e : auditEvents.findAllByOrderByOccurredAtAscIdAsc()) {
            out.append(Csv.row(java.util.Arrays.asList(e.getId(), e.getOccurredAt(),
                    e.getActor() == null ? "system" : e.getActor().getUsername(), e.getAction(), e.getEntityType(),
                    e.getEntityId(), e.getDetails())));
        }
        return out.toString();
    }

    public List<AuditView> recentAudit() {
        return auditEvents.findTop200ByOrderByOccurredAtDescIdDesc().stream().map(AuditView::of).toList();
    }

    public List<AuditView> auditFor(String entityType, Long entityId) {
        return auditEvents.findByEntityTypeAndEntityIdOrderByIdAsc(entityType, entityId).stream()
                .map(AuditView::of).toList();
    }

    public List<SodRuleView> sodRules() {
        Map<Long, Entitlement> byId = entitlementsById();
        return sodRules.findAll().stream()
                .map(r -> new SodRuleView(r.getId(), byId.get(r.getEntitlementA()).getCode(),
                        byId.get(r.getEntitlementB()).getCode(), r.getReason()))
                .toList();
    }

    /** People who currently hold two conflicting entitlements. Should be empty; a new rule can make it not. */
    public List<SodViolationView> sodViolations() {
        Map<Long, Set<Long>> byUser = new HashMap<>();
        for (AccessGrant g : grants.findAllActiveWithDetails()) {
            byUser.computeIfAbsent(g.getUser().getId(), k -> new HashSet<>()).add(g.getEntitlement().getId());
        }
        List<SodRules.Rule> rules = sodRules.findAll().stream()
                .map(r -> new SodRules.Rule(r.getEntitlementA(), r.getEntitlementB(), r.getReason())).toList();
        Map<Long, Entitlement> byId = entitlementsById();
        Map<Long, AppUser> people = users.findAll().stream().collect(Collectors.toMap(AppUser::getId, Function.identity()));
        return SodRules.violations(byUser, rules).stream()
                .map(v -> new SodViolationView(Person.of(people.get(v.userId())), byId.get(v.entitlementA()).getCode(),
                        byId.get(v.entitlementB()).getCode(), v.reason()))
                .toList();
    }

    private Map<Long, Entitlement> entitlementsById() {
        return entitlements.findAll().stream().collect(Collectors.toMap(Entitlement::getId, Function.identity()));
    }
}
