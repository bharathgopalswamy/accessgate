package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.ReviewCampaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewCampaignRepository extends JpaRepository<ReviewCampaign, Long> {
    List<ReviewCampaign> findAllByOrderByStartedAtDesc();
}
