package com.linguanova.idiomago.presentation.dto.challenge;

import java.time.LocalDateTime;

public record ChallengeProgressDTO(
        Long id,
        String slug,
        String title,
        String description,
        String challengeType,
        String icon,
        String situationSlug,
        String situationName,
        int targetCount,
        int currentCount,
        boolean completed,
        LocalDateTime completedAt
) {
}
