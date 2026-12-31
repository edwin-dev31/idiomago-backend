package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.ReviewLogEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.vault.IReviewLogRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.progress.DailyActivityDTO;
import com.linguanova.idiomago.presentation.dto.progress.ProgressSummaryDTO;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ProgressService {

	private final ILearningItemRepository itemRepository;
	private final IReviewLogRepository reviewLogRepository;
	private final IUserRepository userRepository;

	public ProgressService(
			ILearningItemRepository itemRepository,
			IReviewLogRepository reviewLogRepository,
			IUserRepository userRepository) {
		this.itemRepository = itemRepository;
		this.reviewLogRepository = reviewLogRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public ProgressSummaryDTO getSummary(Long userId) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

		LocalDateTime now = LocalDateTime.now();
		LocalDate today = now.toLocalDate();

		long dueToday = itemRepository.countDueByUserId(userId, now);
		long reviewedToday = reviewLogRepository.countByUserIdAndReviewedAtBetween(
				userId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());

		Map<MasteryStatus, Long> countsByStatus = new EnumMap<>(MasteryStatus.class);
		long totalItems = 0;
		for (MasteryStatus status : MasteryStatus.values()) {
			long count = itemRepository.countByUserIdAndMasteryStatus(userId, status);
			countsByStatus.put(status, count);
			totalItems += count;
		}

		long difficultItemsCount = itemRepository.findDifficultItems(userId, PageRequest.of(0, 1000)).size();

		List<ReviewLogEntity> allLogs = reviewLogRepository.findByUserIdOrderByReviewedAtDesc(userId);
		int[] streaks = computeStreaks(allLogs, today);

		int dailyGoal = user.getDailyGoal() != null ? user.getDailyGoal() : 15;

		return new ProgressSummaryDTO(
				dueToday,
				reviewedToday,
				dailyGoal,
				streaks[0],
				streaks[1],
				totalItems,
				difficultItemsCount,
				countsByStatus
		);
	}

	@Transactional(readOnly = true)
	public List<DailyActivityDTO> getHistory(Long userId, int days) {
		int safeDays = Math.min(Math.max(days, 1), 365);
		LocalDate today = LocalDate.now();
		LocalDate startDate = today.minusDays(safeDays - 1L);

		List<ReviewLogEntity> logs = reviewLogRepository
				.findByUserIdAndReviewedAtGreaterThanEqualOrderByReviewedAtDesc(userId, startDate.atStartOfDay());

		Map<LocalDate, Long> reviewsByDate = new HashMap<>();
		Map<LocalDate, Long> masteredByDate = new HashMap<>();

		for (ReviewLogEntity log : logs) {
			LocalDate date = log.getReviewedAt().toLocalDate();
			reviewsByDate.merge(date, 1L, Long::sum);
			if (log.getNewStatus() == MasteryStatus.MASTERED && log.getPreviousStatus() != MasteryStatus.MASTERED) {
				masteredByDate.merge(date, 1L, Long::sum);
			}
		}

		List<DailyActivityDTO> result = new ArrayList<>(safeDays);
		for (int i = 0; i < safeDays; i++) {
			LocalDate d = startDate.plusDays(i);
			result.add(new DailyActivityDTO(
					d,
					reviewsByDate.getOrDefault(d, 0L),
					masteredByDate.getOrDefault(d, 0L)
			));
		}
		return result;
	}

	@Transactional
	public int updateDailyGoal(Long userId, int dailyGoal) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
		user.setDailyGoal(dailyGoal);
		userRepository.save(user);
		return dailyGoal;
	}

	int[] computeStreaks(List<ReviewLogEntity> logs, LocalDate today) {
		if (logs == null || logs.isEmpty()) {
			return new int[]{0, 0};
		}

		TreeSet<LocalDate> activeDays = new TreeSet<>();
		for (ReviewLogEntity log : logs) {
			if (log.getReviewedAt() != null) {
				activeDays.add(log.getReviewedAt().toLocalDate());
			}
		}

		if (activeDays.isEmpty()) {
			return new int[]{0, 0};
		}

		// Longest streak
		int longest = 0;
		int running = 0;
		LocalDate prev = null;
		for (LocalDate day : activeDays) {
			if (prev != null && prev.plusDays(1).equals(day)) {
				running++;
			} else {
				running = 1;
			}
			longest = Math.max(longest, running);
			prev = day;
		}

		// Current streak (active if reviewed today or yesterday)
		int current = 0;
		LocalDate cursor = activeDays.contains(today) ? today : today.minusDays(1);
		while (activeDays.contains(cursor)) {
			current++;
			cursor = cursor.minusDays(1);
		}

		return new int[]{current, longest};
	}
}
