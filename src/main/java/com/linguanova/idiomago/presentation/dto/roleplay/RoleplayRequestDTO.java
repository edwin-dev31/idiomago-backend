package com.linguanova.idiomago.presentation.dto.roleplay;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RoleplayRequestDTO(
        @NotBlank @Size(max = 300) String scenario,
        @Size(max = 500) String customContext,
        @Size(max = 16) String targetLanguage,
        @Size(max = 16) String nativeLanguage,
        @Size(max = 8) String level,
        @NotBlank @Size(max = 1000) String userMessage,
        @Size(max = 20) List<@Valid RoleplayTurnDTO> history,
        @Size(max = 10) List<@Size(max = 120) String> targetExpressions
) {
}
