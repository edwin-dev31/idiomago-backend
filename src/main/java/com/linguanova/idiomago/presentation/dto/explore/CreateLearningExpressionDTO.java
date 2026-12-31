package com.linguanova.idiomago.presentation.dto.explore;

import com.linguanova.idiomago.util.enums.ExpressionRegister;
import com.linguanova.idiomago.util.enums.ExpressionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateLearningExpressionDTO(
        @NotBlank @Size(max = 64) String situationSlug,
        @NotNull ExpressionType type,
        @Size(max = 16) String languageCode,
        @NotBlank @Size(max = 200) String expression,
        @Size(max = 40) String baseVerb,
        @NotBlank @Size(max = 320) String meaningEs,
        @Size(max = 320) String literalMeaning,
        ExpressionRegister register,
        @NotBlank String exampleSentence,
        @NotBlank String exampleTranslation,
        @Size(max = 400) String nuanceNote,
        @Size(max = 512) String audioUrl
) {}
