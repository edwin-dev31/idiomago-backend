package com.linguanova.idiomago.presentation.dto.translator;

public record TranslateResponseDTO(
        String translatedText,
        String detectedSourceLang
) {
}
