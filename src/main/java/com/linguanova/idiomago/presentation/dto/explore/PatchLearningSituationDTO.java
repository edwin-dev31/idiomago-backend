package com.linguanova.idiomago.presentation.dto.explore;

import jakarta.validation.constraints.Size;

public record PatchLearningSituationDTO(
        @Size(max = 120) String name,
        @Size(max = 320) String description,
        @Size(max = 40) String icon,
        Integer sortOrder
) {}
