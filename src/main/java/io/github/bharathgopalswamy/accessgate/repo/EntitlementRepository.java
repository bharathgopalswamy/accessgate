package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.Entitlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EntitlementRepository extends JpaRepository<Entitlement, Long> {

    @Query("select e from Entitlement e join fetch e.system s join fetch s.owner order by s.name, e.name")
    List<Entitlement> findAllWithSystem();
}
