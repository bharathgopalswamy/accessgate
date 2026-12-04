package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.AppSystem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppSystemRepository extends JpaRepository<AppSystem, Long> {
    List<AppSystem> findByOwnerIdOrderByName(Long ownerId);
}
