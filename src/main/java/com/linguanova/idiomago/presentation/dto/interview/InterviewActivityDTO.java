package com.linguanova.idiomago.presentation.dto.interview;

import java.time.LocalDateTime;
import java.util.List;

public record InterviewActivityDTO(
        Long id,
        String slug,
        String domain,
        String roleFocus,
        String category,
        String activityType,
        String level,
        String languageCode,
        String nativeLanguageCode,
        String title,
        String promptEs,
        String promptTarget,
        String sampleAnswer,
        String sampleAnswerEs,
        String tipEs,
        List<String> options,
        String correctAnswer,
        List<String> wordBank,
        List<InterviewVocabDTO> keyVocab,
        boolean completed,
        int bestScore,
        int attempts,
        LocalDateTime completedAt
) {
}
