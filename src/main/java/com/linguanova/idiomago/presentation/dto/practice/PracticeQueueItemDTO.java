package com.linguanova.idiomago.presentation.dto.practice;

import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.ReviewRating;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PracticeQueueItemDTO {
	private LearningItemDTO item;
	private ExerciseMode suggestedMode;
	private Map<ReviewRating, Integer> intervalPreviews;
}
