package com.linguanova.idiomago.presentation.dto.scenes;

import java.util.List;

public record LearningSceneDTO(
        Long id,
        String slug,
        String title,
        String level,
        String sceneType,
        String summary,
        String languageCode,
        Long situationId,
        String situationSlug,
        String situationName,
        List<SceneLineDTO> lines
) {
}
