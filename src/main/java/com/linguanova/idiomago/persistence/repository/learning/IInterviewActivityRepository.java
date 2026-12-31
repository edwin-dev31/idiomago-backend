package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.InterviewActivityEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IInterviewActivityRepository
        extends JpaRepository<InterviewActivityEntity, Long>, JpaSpecificationExecutor<InterviewActivityEntity> {
    Optional<InterviewActivityEntity> findBySlug(String slug);
}
