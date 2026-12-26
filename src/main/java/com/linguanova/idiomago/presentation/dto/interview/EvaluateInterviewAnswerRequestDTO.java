package com.linguanova.idiomago.presentation.dto.interview;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EvaluateInterviewAnswerRequestDTO(
        @NotBlank @Size(max = 600) String promptEs,
        @NotBlank @Size(max = 1500) String userAnswer,
        @Size(max = 600) String sampleAnswer,
        @Size(max = 40) String roleFocus,
        @Size(max = 16) String targetLanguage,
        @Size(max = 16) String nativeLanguage
) {
}
