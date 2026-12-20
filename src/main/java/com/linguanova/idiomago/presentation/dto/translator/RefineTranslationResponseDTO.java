package com.linguanova.idiomago.presentation.dto.translator;

import java.util.List;

public record RefineTranslationResponseDTO(
        String refinedTranslation,
        List<RefinedIdiomDTO> idioms,
        String nuanceNote
) {
}
