package com.linguanova.idiomago.persistence.repository.learning;

import com.linguanova.idiomago.persistence.entity.learning.UserChallengeProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IUserChallengeProgressRepository extends JpaRepository<UserChallengeProgressEntity, Long> {
    List<UserChallengeProgressEntity> findByUserId(Long userId);
    Optional<UserChallengeProgressEntity> findByUserIdAndChallengeId(Long userId, Long challengeId);
}
