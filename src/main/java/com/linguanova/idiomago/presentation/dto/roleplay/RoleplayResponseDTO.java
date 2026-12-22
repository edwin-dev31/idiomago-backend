package com.linguanova.idiomago.presentation.dto.roleplay;

import java.util.List;

public record RoleplayResponseDTO(
        String reply,
        String translation,
        String feedback,
        List<String> usedExpressions,
        List<String> suggestedReplies
) {
}
