package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningSituationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ILearningSituationRepository extends JpaRepository<LearningSituationEntity, Long> {
    List<LearningSituationEntity> findAllByOrderBySortOrderAscIdAsc();
    Optional<LearningSituationEntity> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
