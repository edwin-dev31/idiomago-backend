package com.linguanova.idiomago.presentation.dto.interview;

public record CategoryProgressDTO(
        String category,
        int total,
        int completed
) {
}
