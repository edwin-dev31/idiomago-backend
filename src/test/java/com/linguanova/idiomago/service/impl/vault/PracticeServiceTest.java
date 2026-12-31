package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.vault.ReviewLogEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.vault.IReviewLogRepository;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewRequestDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewResponseDTO;
import com.linguanova.idiomago.service.srs.SpacedRepetitionEngine;
import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.enums.ReviewRating;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PracticeServiceTest {

	@Mock
	private ILearningItemRepository itemRepository;
	@Mock
	private IReviewLogRepository reviewLogRepository;
	@Mock
	private LearningItemService learningItemService;

	private PracticeService service;

	@BeforeEach
	void setUp() {
		service = new PracticeService(
				itemRepository, reviewLogRepository, learningItemService, new SpacedRepetitionEngine());
	}

	@Test
	void submitReview_updatesItemAndPersistsReviewLog() {
		UserEntity user = new UserEntity();
		user.setId(1L);

		LearningItemEntity item = new LearningItemEntity();
		item.setId(42L);
		item.setUser(user);
		item.setMasteryStatus(MasteryStatus.NEW);
		item.setRepetitions(0);
		item.setIntervalDays(0);
		item.setEaseFactor(2.5);
		item.setLapses(0);

		SubmitReviewRequestDTO request = new SubmitReviewRequestDTO();
		request.setLearningItemId(42L);
		request.setRating(ReviewRating.GOOD);
		request.setExerciseMode(ExerciseMode.CLOZE);

		when(itemRepository.findByIdAndUserId(42L, 1L)).thenReturn(Optional.of(item));
		when(itemRepository.save(any(LearningItemEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(reviewLogRepository.save(any(ReviewLogEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		SubmitReviewResponseDTO response = service.submitReview(1L, request);

		assertEquals(42L, response.getLearningItemId());
		assertEquals(MasteryStatus.NEW, response.getPreviousStatus());
		assertEquals(MasteryStatus.LEARNING, response.getNewStatus());
		assertEquals(1, response.getNewIntervalDays());
		assertNotNull(response.getNextReviewAt());

		ArgumentCaptor<ReviewLogEntity> logCaptor = ArgumentCaptor.forClass(ReviewLogEntity.class);
		verify(reviewLogRepository).save(logCaptor.capture());
		assertEquals(ExerciseMode.CLOZE, logCaptor.getValue().getExerciseMode());
		assertEquals(ReviewRating.GOOD, logCaptor.getValue().getRating());
	}

	@Test
	void submitReview_itemNotOwnedByUser_throwsResourceNotFound() {
		SubmitReviewRequestDTO request = new SubmitReviewRequestDTO();
		request.setLearningItemId(99L);
		request.setRating(ReviewRating.GOOD);

		when(itemRepository.findByIdAndUserId(99L, 2L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.submitReview(2L, request));
		verify(reviewLogRepository, never()).save(any());
	}
}
