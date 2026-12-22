package com.linguanova.idiomago.presentation.dto.scenes;

import java.util.List;

public record SceneLineDTO(
        String speaker,
        String text,
        String translation,
        List<SceneHighlightDTO> highlights
) {
}
