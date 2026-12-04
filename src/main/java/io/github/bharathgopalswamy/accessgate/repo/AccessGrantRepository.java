package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.AccessGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface AccessGrantRepository extends JpaRepository<AccessGrant, Long> {

    List<AccessGrant> findByUserIdAndRevokedAtIsNull(Long userId);

    boolean existsByUserIdAndEntitlementIdAndRevokedAtIsNull(Long userId, Long entitlementId);

    /** Active grants whose end date has passed. */
    List<AccessGrant> findByRevokedAtIsNullAndEndDateBefore(LocalDate date);

    @Query("""
            select g from AccessGrant g
              join fetch g.user u
              join fetch g.entitlement e
              join fetch e.system s
              join fetch s.owner
            where g.revokedAt is null
            order by u.displayName, s.name, e.name
            """)
    List<AccessGrant> findAllActiveWithDetails();
}
