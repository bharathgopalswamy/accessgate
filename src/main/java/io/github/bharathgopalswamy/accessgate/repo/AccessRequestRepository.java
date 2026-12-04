package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.AccessRequest;
import io.github.bharathgopalswamy.accessgate.rules.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AccessRequestRepository extends JpaRepository<AccessRequest, Long> {

    List<AccessRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);

    List<AccessRequest> findByRequesterIdAndStatusIn(Long requesterId, Collection<RequestStatus> statuses);

    boolean existsByRequesterIdAndEntitlementIdAndStatusIn(Long requesterId, Long entitlementId,
                                                           Collection<RequestStatus> statuses);

    /** Requests waiting for this person: as the requester's manager, or as the system owner. */
    @Query("""
            select r from AccessRequest r
              join fetch r.requester u
              join fetch r.entitlement e
              join fetch e.system s
            where (r.status = :pendingManager and u.manager.id = :actorId)
               or (r.status = :pendingOwner and s.owner.id = :actorId)
            order by r.createdAt
            """)
    List<AccessRequest> findWaitingFor(@Param("actorId") Long actorId,
                                       @Param("pendingManager") RequestStatus pendingManager,
                                       @Param("pendingOwner") RequestStatus pendingOwner);
}
