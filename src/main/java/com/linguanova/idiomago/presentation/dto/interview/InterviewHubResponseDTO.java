package com.linguanova.idiomago.presentation.dto.interview;

import java.util.List;

public record InterviewHubResponseDTO(
        int totalActivities,
        int completedActivities,
        int averageScore,
        List<CategoryProgressDTO> progressByCategory,
        List<InterviewActivityDTO> activities
) {
}
