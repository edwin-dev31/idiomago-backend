package com.linguanova.idiomago.presentation.dto.explore;

public record LearningSituationDTO(
        Long id,
        String slug,
        String name,
        String description,
        String icon,
        Integer sortOrder,
        long totalCount,
        long phrasalVerbCount,
        long idiomCount,
        long vocabularyCount,
        long falseFriendCount
) {}
