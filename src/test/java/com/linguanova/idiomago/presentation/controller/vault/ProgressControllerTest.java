package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.progress.DailyActivityDTO;
import com.linguanova.idiomago.presentation.dto.progress.ProgressSummaryDTO;
import com.linguanova.idiomago.presentation.dto.progress.UpdateDailyGoalDTO;
import com.linguanova.idiomago.service.impl.vault.ProgressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressControllerTest {

    @Mock
    private ProgressService progressService;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private ProgressController controller;

    @BeforeEach
    void setUp() {
        controller = new ProgressController(progressService, authenticatedUserService);
    }

    @Test
    void summaryHistoryAndGoal_delegateWithAuthenticatedUser() {
        ProgressSummaryDTO summary = new ProgressSummaryDTO();
        DailyActivityDTO activity = new DailyActivityDTO();
        UpdateDailyGoalDTO goalDto = new UpdateDailyGoalDTO();
        goalDto.setDailyGoal(25);

        when(authenticatedUserService.getCurrentUserId()).thenReturn(5L);
        when(progressService.getSummary(5L)).thenReturn(summary);
        when(progressService.getHistory(5L, 30)).thenReturn(List.of(activity));
        when(progressService.updateDailyGoal(5L, 25)).thenReturn(25);

        assertSame(summary, controller.getSummary().getBody());
        assertEquals(1, controller.getHistory(30).getBody().size());
        assertEquals(Map.of("dailyGoal", 25), controller.updateDailyGoal(goalDto).getBody());
    }
}
