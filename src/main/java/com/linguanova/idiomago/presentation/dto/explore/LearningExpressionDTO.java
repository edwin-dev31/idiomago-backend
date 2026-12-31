package com.linguanova.idiomago.presentation.dto.explore;

import com.linguanova.idiomago.util.enums.ExpressionRegister;
import com.linguanova.idiomago.util.enums.ExpressionType;

public record LearningExpressionDTO(
        Long id,
        Long situationId,
        String situationSlug,
        String situationName,
        ExpressionType type,
        String languageCode,
        String expression,
        String baseVerb,
        String meaningEs,
        String literalMeaning,
        ExpressionRegister register,
        String exampleSentence,
        String exampleTranslation,
        String nuanceNote,
        String audioUrl
) {}
