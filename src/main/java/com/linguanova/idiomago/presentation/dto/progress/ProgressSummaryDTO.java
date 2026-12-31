package com.linguanova.idiomago.presentation.dto.progress;

import com.linguanova.idiomago.util.enums.MasteryStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProgressSummaryDTO {
	private long dueToday;
	private long reviewedToday;
	private int dailyGoal;
	private int currentStreakDays;
	private int longestStreakDays;
	private long totalItems;
	private long difficultItemsCount;
	private Map<MasteryStatus, Long> countsByStatus;
}
