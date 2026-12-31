package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.ReviewLogEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.vault.IReviewLogRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.progress.DailyActivityDTO;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

	@Mock
	private ILearningItemRepository itemRepository;
	@Mock
	private IReviewLogRepository reviewLogRepository;
	@Mock
	private IUserRepository userRepository;

	private ProgressService service;

	@BeforeEach
	void setUp() {
		service = new ProgressService(itemRepository, reviewLogRepository, userRepository);
	}

	@Test
	void computeStreaks_calculatesCurrentAndLongestAcrossGaps() {
		LocalDate today = LocalDate.of(2026, 12, 20);

		List<ReviewLogEntity> logs = List.of(
				logAt(today.atTime(9, 0)),
				logAt(today.minusDays(1).atTime(14, 0)),
				// gap on today - 2
				logAt(today.minusDays(3).atTime(10, 0)),
				logAt(today.minusDays(4).atTime(10, 0)),
				logAt(today.minusDays(5).atTime(10, 0)),
				logAt(today.minusDays(6).atTime(10, 0))
		);

		int[] streaks = service.computeStreaks(logs, today);

		assertEquals(2, streaks[0]); // current streak: today + yesterday
		assertEquals(4, streaks[1]); // longest streak: 4 consecutive days earlier
	}

	@Test
	void computeStreaks_activeYesterdayStillCountsAsCurrentStreak() {
		LocalDate today = LocalDate.of(2026, 12, 20);
		List<ReviewLogEntity> logs = List.of(
				logAt(today.minusDays(1).atTime(18, 0)),
				logAt(today.minusDays(2).atTime(18, 0))
		);

		int[] streaks = service.computeStreaks(logs, today);

		assertEquals(2, streaks[0]);
		assertEquals(2, streaks[1]);
	}

	@Test
	void getHistory_returnsContinuousBucketsWithMasteredCount() {
		LocalDate today = LocalDate.now();
		ReviewLogEntity masteredLog = logAt(today.atTime(10, 0));
		masteredLog.setPreviousStatus(MasteryStatus.REVIEWING);
		masteredLog.setNewStatus(MasteryStatus.MASTERED);

		ReviewLogEntity regularLog = logAt(today.atTime(11, 0));
		regularLog.setPreviousStatus(MasteryStatus.LEARNING);
		regularLog.setNewStatus(MasteryStatus.LEARNING);

		when(reviewLogRepository.findByUserIdAndReviewedAtGreaterThanEqualOrderByReviewedAtDesc(eq(1L), any()))
				.thenReturn(List.of(masteredLog, regularLog));

		List<DailyActivityDTO> history = service.getHistory(1L, 7);

		assertEquals(7, history.size());
		DailyActivityDTO todayBucket = history.get(6);
		assertEquals(today, todayBucket.getDate());
		assertEquals(2, todayBucket.getReviewsCount());
		assertEquals(1, todayBucket.getMasteredCount());
	}

	@Test
	void updateDailyGoal_persistsNewGoalOnUser() {
		UserEntity user = new UserEntity();
		user.setId(1L);
		user.setDailyGoal(15);

		when(userRepository.findById(1L)).thenReturn(Optional.of(user));

		int updated = service.updateDailyGoal(1L, 25);

		assertEquals(25, updated);
		assertEquals(25, user.getDailyGoal());
		verify(userRepository).save(user);
	}

	private ReviewLogEntity logAt(LocalDateTime dateTime) {
		ReviewLogEntity log = new ReviewLogEntity();
		log.setReviewedAt(dateTime);
		return log;
	}
}
