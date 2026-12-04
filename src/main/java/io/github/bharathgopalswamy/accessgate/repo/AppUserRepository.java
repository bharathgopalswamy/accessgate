package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    /** Loads the manager too, so the signed-in user can be used outside a transaction. */
    @EntityGraph(attributePaths = "manager")
    Optional<AppUser> findByUsername(String username);
}
