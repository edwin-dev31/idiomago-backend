package com.linguanova.idiomago.presentation.dto.practice;

import com.linguanova.idiomago.util.enums.MasteryStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SubmitReviewResponseDTO {
	private Long learningItemId;
	private MasteryStatus previousStatus;
	private MasteryStatus newStatus;
	private int newIntervalDays;
	private double newEaseFactor;
	private LocalDateTime nextReviewAt;
}
