package com.linguanova.idiomago.persistence.repository.vault;

import com.linguanova.idiomago.persistence.entity.vault.ReviewLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface IReviewLogRepository extends JpaRepository<ReviewLogEntity, Long> {

	long countByUserIdAndReviewedAtBetween(Long userId, LocalDateTime start, LocalDateTime end);

	List<ReviewLogEntity> findByUserIdAndReviewedAtGreaterThanEqualOrderByReviewedAtDesc(
		Long userId, LocalDateTime since
	);

	List<ReviewLogEntity> findByUserIdOrderByReviewedAtDesc(Long userId);
}
