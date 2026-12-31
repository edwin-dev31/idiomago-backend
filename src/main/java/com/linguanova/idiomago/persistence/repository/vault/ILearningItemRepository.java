package com.linguanova.idiomago.persistence.repository.vault;

import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ILearningItemRepository
		extends JpaRepository<LearningItemEntity, Long>, JpaSpecificationExecutor<LearningItemEntity> {

	Optional<LearningItemEntity> findByIdAndUserId(Long id, Long userId);

	boolean existsByUserIdAndSourceTextIgnoreCase(Long userId, String sourceText);

	@Query("""
		SELECT LOWER(TRIM(i.sourceText)), LOWER(TRIM(i.sourceLanguageCode)), LOWER(TRIM(i.targetLanguageCode))
		FROM LearningItemEntity i
		WHERE i.user.id = :userId
		""")
	List<Object[]> findExistingKeysByUserId(@Param("userId") Long userId);

	long countByUserIdAndMasteryStatus(Long userId, MasteryStatus masteryStatus);

	@Query("""
		SELECT COUNT(i) FROM LearningItemEntity i
		WHERE i.user.id = :userId
		  AND i.studyEnabled = true
		  AND (i.nextReviewAt IS NULL OR i.nextReviewAt <= :now)
		""")
	long countDueByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

	@Query("""
		SELECT i FROM LearningItemEntity i
		WHERE i.user.id = :userId
		  AND i.studyEnabled = true
		  AND i.masteryStatus <> :newStatus
		  AND i.nextReviewAt IS NOT NULL
		  AND i.nextReviewAt <= :now
		ORDER BY i.nextReviewAt ASC
		""")
	List<LearningItemEntity> findDueReviews(
		@Param("userId") Long userId,
		@Param("newStatus") MasteryStatus newStatus,
		@Param("now") LocalDateTime now,
		Pageable pageable
	);

	@Query("""
		SELECT i FROM LearningItemEntity i
		WHERE i.user.id = :userId
		  AND i.studyEnabled = true
		  AND i.masteryStatus = :newStatus
		ORDER BY i.createdAt ASC
		""")
	List<LearningItemEntity> findNewItems(
		@Param("userId") Long userId,
		@Param("newStatus") MasteryStatus newStatus,
		Pageable pageable
	);

	@Query("""
		SELECT i FROM LearningItemEntity i
		WHERE i.user.id = :userId
		  AND i.studyEnabled = true
		  AND (i.lapses > 0 OR i.easeFactor < 2.2)
		ORDER BY i.lapses DESC, i.easeFactor ASC
		""")
	List<LearningItemEntity> findDifficultItems(@Param("userId") Long userId, Pageable pageable);

	@Query("""
		SELECT COUNT(i) FROM LearningItemEntity i
		JOIN i.collections c
		WHERE c.id = :collectionId AND i.user.id = :userId
		""")
	long countByCollectionIdAndUserId(@Param("collectionId") Long collectionId, @Param("userId") Long userId);

	@Query("""
		SELECT COUNT(i) FROM LearningItemEntity i
		JOIN i.collections c
		WHERE c.id = :collectionId
		  AND i.user.id = :userId
		  AND i.studyEnabled = true
		  AND (i.nextReviewAt IS NULL OR i.nextReviewAt <= :now)
		""")
	long countDueByCollectionIdAndUserId(
		@Param("collectionId") Long collectionId,
		@Param("userId") Long userId,
		@Param("now") LocalDateTime now
	);
}
