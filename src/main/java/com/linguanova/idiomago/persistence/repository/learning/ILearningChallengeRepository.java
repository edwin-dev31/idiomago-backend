package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningChallengeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ILearningChallengeRepository extends JpaRepository<LearningChallengeEntity, Long> {
    List<LearningChallengeEntity> findAllByOrderBySortOrderAscIdAsc();
    Optional<LearningChallengeEntity> findBySlug(String slug);
}
