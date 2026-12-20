package com.linguanova.idiomago.presentation.dto.translator;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefineTranslationRequestDTO(
        @NotBlank(message = "Text is required")
        @Size(max = 2000, message = "Text must be at most 2000 characters")
        String text,

        @NotBlank(message = "Source language is required")
        @Size(max = 16)
        String sourceLang,

        @NotBlank(message = "Target language is required")
        @Size(max = 16)
        String targetLang,

        @Size(max = 2000)
        String draftTranslation
) {
}
