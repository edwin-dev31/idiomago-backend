package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.words.OpenAIService;
import com.linguanova.idiomago.persistence.entity.learning.InterviewActivityEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.learning.UserInterviewProgressEntity;
import com.linguanova.idiomago.persistence.repository.learning.IInterviewActivityRepository;
import com.linguanova.idiomago.persistence.repository.learning.IUserInterviewProgressRepository;
import com.linguanova.idiomago.presentation.dto.interview.CompleteInterviewActivityRequestDTO;
import com.linguanova.idiomago.presentation.dto.interview.InterviewActivityDTO;
import com.linguanova.idiomago.presentation.dto.interview.InterviewHubResponseDTO;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InterviewPrepServiceTest {

    @Mock
    private IInterviewActivityRepository activityRepository;
    @Mock
    private IUserInterviewProgressRepository progressRepository;
    @Mock
    private AuthenticatedUserService authenticatedUserService;
    @Mock
    private OpenAIService openAIService;

    private InterviewPrepService service;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        service = new InterviewPrepService(
                activityRepository,
                progressRepository,
                authenticatedUserService,
                openAIService,
                JsonMapper.builder().build()
        );
        user = new UserEntity();
        user.setId(7L);
        user.setEmail("demo@idiomago.local");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getHub_computesProgressAndParsesPayload() {
        InterviewActivityEntity act = InterviewActivityEntity.builder()
                .id(1L)
                .slug("personal-intro-fill-blank")
                .roleFocus("BACKEND")
                .category("PERSONAL")
                .activityType("FILL_BLANK")
                .level("A2")
                .title("Intro")
                .promptEs("Completa")
                .promptTarget("I have experience _____ APIs.")
                .sampleAnswer("I have experience building APIs.")
                .payloadJson("""
                        {
                          "options": ["building", "to build"],
                          "correctAnswer": "building",
                          "keyVocab": [{"expression": "scalable APIs", "meaningEs": "APIs escalables"}]
                        }
                        """)
                .build();

        UserInterviewProgressEntity prog = UserInterviewProgressEntity.builder()
                .user(user)
                .activity(act)
                .completed(true)
                .bestScore(90)
                .attempts(1)
                .build();

        when(authenticatedUserService.getCurrentUser()).thenReturn(user);
        when(activityRepository.findAll(any(Sort.class))).thenReturn(List.of(act));
        when(progressRepository.findByUserId(7L)).thenReturn(List.of(prog));
        when(activityRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(act));

        InterviewHubResponseDTO hub = service.getHub("BACKEND", "PERSONAL", null, "en");

        assertEquals(1, hub.totalActivities());
        assertEquals(1, hub.completedActivities());
        assertEquals(90, hub.averageScore());
        assertEquals(1, hub.activities().size());
        assertEquals(2, hub.activities().get(0).options().size());
        assertEquals("building", hub.activities().get(0).correctAnswer());
        assertEquals(1, hub.activities().get(0).keyVocab().size());
    }

    @Test
    void completeActivity_marksCompletedWhenScoreAtLeast60() {
        InterviewActivityEntity act = InterviewActivityEntity.builder()
                .id(1L)
                .slug("personal-project-planning-translate")
                .roleFocus("FULLSTACK")
                .category("PERSONAL")
                .activityType("TRANSLATE_BUILD")
                .title("Planning")
                .promptEs("Test")
                .sampleAnswer("Last year I worked on a project.")
                .payloadJson("{}")
                .build();

        when(authenticatedUserService.getCurrentUser()).thenReturn(user);
        when(activityRepository.findBySlug("personal-project-planning-translate")).thenReturn(Optional.of(act));
        when(progressRepository.findByUserIdAndActivityId(7L, 1L)).thenReturn(Optional.empty());
        when(progressRepository.save(any(UserInterviewProgressEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewActivityDTO result = service.completeActivity(
                "personal-project-planning-translate",
                new CompleteInterviewActivityRequestDTO(85, "Last year I worked on a project.")
        );

        assertTrue(result.completed());
        assertEquals(85, result.bestScore());
        assertEquals(1, result.attempts());
    }

    @Test
    void completeActivity_throwsNotFoundWhenSlugMissing() {
        when(authenticatedUserService.getCurrentUser()).thenReturn(user);
        when(activityRepository.findBySlug("missing")).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.completeActivity("missing", new CompleteInterviewActivityRequestDTO(80, "hi"))
        );
    }
}
