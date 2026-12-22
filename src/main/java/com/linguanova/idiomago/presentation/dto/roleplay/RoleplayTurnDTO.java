package com.linguanova.idiomago.presentation.dto.roleplay;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleplayTurnDTO(
        @NotBlank String role,
        @NotBlank @Size(max = 1000) String content
) {
}
