package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.UserInterviewProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IUserInterviewProgressRepository extends JpaRepository<UserInterviewProgressEntity, Long> {
    List<UserInterviewProgressEntity> findByUserId(Long userId);
    Optional<UserInterviewProgressEntity> findByUserIdAndActivityId(Long userId, Long activityId);
}
