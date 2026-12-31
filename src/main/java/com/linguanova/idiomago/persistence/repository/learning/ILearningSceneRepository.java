package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningSceneEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ILearningSceneRepository
        extends JpaRepository<LearningSceneEntity, Long>, JpaSpecificationExecutor<LearningSceneEntity> {
    Optional<LearningSceneEntity> findBySlug(String slug);
}
