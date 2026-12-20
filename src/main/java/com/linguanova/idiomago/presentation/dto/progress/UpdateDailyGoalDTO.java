package com.linguanova.idiomago.presentation.dto.progress;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateDailyGoalDTO {

	@NotNull(message = "dailyGoal is required")
	@Min(value = 1, message = "Daily goal must be at least 1")
	@Max(value = 500, message = "Daily goal must be at most 500")
	private Integer dailyGoal;
}
