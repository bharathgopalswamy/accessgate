package io.github.bharathgopalswamy.accessgate.service;

import io.github.bharathgopalswamy.accessgate.domain.AppSystem;
import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import io.github.bharathgopalswamy.accessgate.repo.AppSystemRepository;
import io.github.bharathgopalswamy.accessgate.repo.AppUserRepository;
import io.github.bharathgopalswamy.accessgate.repo.EntitlementRepository;
import io.github.bharathgopalswamy.accessgate.service.Views.EntitlementView;
import io.github.bharathgopalswamy.accessgate.service.Views.Me;
import io.github.bharathgopalswamy.accessgate.service.Views.Person;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final EntitlementRepository entitlements;
    private final AppSystemRepository systems;
    private final AppUserRepository users;

    public CatalogService(EntitlementRepository entitlements, AppSystemRepository systems, AppUserRepository users) {
        this.entitlements = entitlements;
        this.systems = systems;
        this.users = users;
    }

    public List<EntitlementView> catalog() {
        return entitlements.findAllWithSystem().stream().map(EntitlementView::of).toList();
    }

    public Me me(AppUser user) {
        AppUser fresh = users.findById(user.getId()).orElseThrow();
        List<String> owned = systems.findByOwnerIdOrderByName(fresh.getId()).stream().map(AppSystem::getName).toList();
        return new Me(fresh.getId(), fresh.getUsername(), fresh.getDisplayName(), fresh.getJobTitle(),
                fresh.getRole().name(), Person.of(fresh.getManager()), owned);
    }
}
