package com.linguanova.idiomago.presentation.dto.explore;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateLearningSituationDTO(
        @NotBlank @Size(max = 64) String slug,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 320) String description,
        @Size(max = 40) String icon,
        Integer sortOrder
) {}
