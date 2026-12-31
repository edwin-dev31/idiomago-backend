package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.persistence.entity.learning.LearningChallengeEntity;
import com.linguanova.idiomago.persistence.entity.learning.UserChallengeProgressEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.learning.ILearningChallengeRepository;
import com.linguanova.idiomago.persistence.repository.learning.IUserChallengeProgressRepository;
import com.linguanova.idiomago.presentation.dto.challenge.ChallengeProgressDTO;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChallengeServiceTest {

    @Mock
    private ILearningChallengeRepository challengeRepository;

    @Mock
    private IUserChallengeProgressRepository progressRepository;

    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private ChallengeService challengeService;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        challengeService = new ChallengeService(challengeRepository, progressRepository, authenticatedUserService);
        user = new UserEntity();
        user.setId(42L);
        user.setEmail("demo@idiomago.local");
    }

    @Test
    void listMyChallenges_mergesProgressForAuthenticatedUser() {
        LearningChallengeEntity c1 = LearningChallengeEntity.builder()
                .id(1L)
                .slug("complete-3-scenes")
                .title("Lector en contexto")
                .description("Completa 3 escenas")
                .challengeType("COMPLETE_SCENE")
                .targetCount(3)
                .icon("book-open")
                .build();

        UserChallengeProgressEntity p1 = UserChallengeProgressEntity.builder()
                .id(100L)
                .user(user)
                .challenge(c1)
                .currentCount(2)
                .completed(false)
                .build();

        when(authenticatedUserService.getCurrentUser()).thenReturn(user);
        when(challengeRepository.findAllByOrderBySortOrderAscIdAsc()).thenReturn(List.of(c1));
        when(progressRepository.findByUserId(42L)).thenReturn(List.of(p1));

        List<ChallengeProgressDTO> list = challengeService.listMyChallenges();

        assertEquals(1, list.size());
        assertEquals(2, list.get(0).currentCount());
        assertEquals(3, list.get(0).targetCount());
        assertFalse(list.get(0).completed());
    }

    @Test
    void incrementChallenge_marksCompletedWhenTargetReached() {
        LearningChallengeEntity c1 = LearningChallengeEntity.builder()
                .id(1L)
                .slug("complete-3-scenes")
                .title("Lector en contexto")
                .description("Completa 3 escenas")
                .challengeType("COMPLETE_SCENE")
                .targetCount(3)
                .icon("book-open")
                .build();

        UserChallengeProgressEntity existing = UserChallengeProgressEntity.builder()
                .id(100L)
                .user(user)
                .challenge(c1)
                .currentCount(2)
                .completed(false)
                .build();

        when(authenticatedUserService.getCurrentUser()).thenReturn(user);
        when(challengeRepository.findBySlug("complete-3-scenes")).thenReturn(Optional.of(c1));
        when(progressRepository.findByUserIdAndChallengeId(42L, 1L)).thenReturn(Optional.of(existing));
        when(progressRepository.save(any(UserChallengeProgressEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        ChallengeProgressDTO updated = challengeService.incrementChallenge("complete-3-scenes", 1);

        assertEquals(3, updated.currentCount());
        assertTrue(updated.completed());
        assertNotNull(updated.completedAt());
    }

    @Test
    void incrementChallenge_throwsNotFoundForUnknownSlug() {
        when(authenticatedUserService.getCurrentUser()).thenReturn(user);
        when(challengeRepository.findBySlug("unknown")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> challengeService.incrementChallenge("unknown", 1));
    }
}
