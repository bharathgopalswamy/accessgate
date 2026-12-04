package io.github.bharathgopalswamy.accessgate.repo;

import io.github.bharathgopalswamy.accessgate.domain.ReviewItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewItemRepository extends JpaRepository<ReviewItem, Long> {

    List<ReviewItem> findByReviewerIdAndCampaignClosedAtIsNullOrderById(Long reviewerId);

    List<ReviewItem> findByCampaignIdOrderById(Long campaignId);
}
