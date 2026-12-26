package com.linguanova.idiomago.presentation.dto.interview;

import java.util.List;

public record EvaluateInterviewAnswerResponseDTO(
        int score,
        String verdict,
        String improvedAnswer,
        String feedback,
        List<InterviewVocabDTO> keyVocab
) {
}
