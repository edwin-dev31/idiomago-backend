package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.practice.PracticeQueueItemDTO;
import com.linguanova.idiomago.presentation.dto.practice.PracticeQueueResponseDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewRequestDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewResponseDTO;
import com.linguanova.idiomago.service.impl.vault.PracticeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PracticeControllerTest {

    @Mock
    private PracticeService practiceService;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private PracticeController controller;

    @BeforeEach
    void setUp() {
        controller = new PracticeController(practiceService, authenticatedUserService);
    }

    @Test
    void queueDifficultAndReview_delegateWithAuthenticatedUser() {
        PracticeQueueResponseDTO queueRes = new PracticeQueueResponseDTO();
        PracticeQueueItemDTO diffItem = new PracticeQueueItemDTO();
        SubmitReviewRequestDTO reviewReq = new SubmitReviewRequestDTO();
        SubmitReviewResponseDTO reviewRes = new SubmitReviewResponseDTO();

        when(authenticatedUserService.getCurrentUserId()).thenReturn(3L);
        when(practiceService.getDailyQueue(3L, 1L, "en", 20, true)).thenReturn(queueRes);
        when(practiceService.getDifficultItems(3L, 15)).thenReturn(List.of(diffItem));
        when(practiceService.submitReview(3L, reviewReq)).thenReturn(reviewRes);

        assertSame(queueRes, controller.getDailyQueue(1L, "en", 20, true).getBody());
        assertEquals(1, controller.getDifficultItems(15).getBody().size());
        assertSame(reviewRes, controller.submitReview(reviewReq).getBody());
    }
}
