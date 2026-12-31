package com.linguanova.idiomago.presentation.dto.explore;

import com.linguanova.idiomago.util.enums.ExpressionRegister;
import com.linguanova.idiomago.util.enums.ExpressionType;
import jakarta.validation.constraints.Size;

public record PatchLearningExpressionDTO(
        @Size(max = 64) String situationSlug,
        ExpressionType type,
        @Size(max = 16) String languageCode,
        @Size(max = 200) String expression,
        @Size(max = 40) String baseVerb,
        @Size(max = 320) String meaningEs,
        @Size(max = 320) String literalMeaning,
        ExpressionRegister register,
        String exampleSentence,
        String exampleTranslation,
        @Size(max = 400) String nuanceNote,
        @Size(max = 512) String audioUrl
) {}
