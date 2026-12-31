package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.persistence.entity.learning.LearningChallengeEntity;
import com.linguanova.idiomago.persistence.entity.learning.UserChallengeProgressEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.learning.ILearningChallengeRepository;
import com.linguanova.idiomago.persistence.repository.learning.IUserChallengeProgressRepository;
import com.linguanova.idiomago.presentation.dto.challenge.ChallengeProgressDTO;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChallengeService {

    private final ILearningChallengeRepository challengeRepository;
    private final IUserChallengeProgressRepository progressRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public ChallengeService(
            ILearningChallengeRepository challengeRepository,
            IUserChallengeProgressRepository progressRepository,
            AuthenticatedUserService authenticatedUserService) {
        this.challengeRepository = challengeRepository;
        this.progressRepository = progressRepository;
        this.authenticatedUserService = authenticatedUserService;
    }

    @Transactional(readOnly = true)
    public List<ChallengeProgressDTO> listMyChallenges() {
        UserEntity user = authenticatedUserService.getCurrentUser();
        List<LearningChallengeEntity> challenges = challengeRepository.findAllByOrderBySortOrderAscIdAsc();
        Map<Long, UserChallengeProgressEntity> progressByChallengeId = new HashMap<>();
        for (UserChallengeProgressEntity p : progressRepository.findByUserId(user.getId())) {
            progressByChallengeId.put(p.getChallenge().getId(), p);
        }

        return challenges.stream()
                .map(c -> toDTO(c, progressByChallengeId.get(c.getId())))
                .toList();
    }

    @Transactional
    public ChallengeProgressDTO incrementChallenge(String slug, int amount) {
        UserEntity user = authenticatedUserService.getCurrentUser();
        LearningChallengeEntity challenge = challengeRepository.findBySlug(slug.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Challenge not found: " + slug));

        int delta = Math.max(1, Math.min(amount, 20));
        UserChallengeProgressEntity progress = progressRepository
                .findByUserIdAndChallengeId(user.getId(), challenge.getId())
                .orElseGet(() -> UserChallengeProgressEntity.builder()
                        .user(user)
                        .challenge(challenge)
                        .currentCount(0)
                        .completed(false)
                        .build());

        int nextCount = Math.min(challenge.getTargetCount(), progress.getCurrentCount() + delta);
        progress.setCurrentCount(nextCount);
        progress.setUpdatedAt(LocalDateTime.now());
        if (nextCount >= challenge.getTargetCount() && !Boolean.TRUE.equals(progress.getCompleted())) {
            progress.setCompleted(true);
            progress.setCompletedAt(LocalDateTime.now());
        }

        UserChallengeProgressEntity saved = progressRepository.save(progress);
        return toDTO(challenge, saved);
    }

    private ChallengeProgressDTO toDTO(LearningChallengeEntity challenge, UserChallengeProgressEntity progress) {
        int current = progress != null ? progress.getCurrentCount() : 0;
        boolean completed = progress != null && Boolean.TRUE.equals(progress.getCompleted());
        LocalDateTime completedAt = progress != null ? progress.getCompletedAt() : null;
        String situationSlug = challenge.getSituation() != null ? challenge.getSituation().getSlug() : null;
        String situationName = challenge.getSituation() != null ? challenge.getSituation().getName() : null;

        return new ChallengeProgressDTO(
                challenge.getId(),
                challenge.getSlug(),
                challenge.getTitle(),
                challenge.getDescription(),
                challenge.getChallengeType(),
                challenge.getIcon(),
                situationSlug,
                situationName,
                challenge.getTargetCount(),
                current,
                completed,
                completedAt
        );
    }
}
