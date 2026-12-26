package com.linguanova.idiomago.presentation.dto.interview;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record CompleteInterviewActivityRequestDTO(
        @Min(0) @Max(100) int score,
        @Size(max = 1500) String userAnswer
) {
}
