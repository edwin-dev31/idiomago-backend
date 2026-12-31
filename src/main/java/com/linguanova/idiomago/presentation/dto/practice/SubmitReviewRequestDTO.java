package com.linguanova.idiomago.presentation.dto.practice;

import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.ReviewRating;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SubmitReviewRequestDTO {

	@NotNull(message = "learningItemId is required")
	private Long learningItemId;

	@NotNull(message = "rating is required")
	private ReviewRating rating;

	private ExerciseMode exerciseMode = ExerciseMode.FLASHCARD;
}
