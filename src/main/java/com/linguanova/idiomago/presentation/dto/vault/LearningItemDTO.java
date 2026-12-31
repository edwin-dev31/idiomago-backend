package com.linguanova.idiomago.presentation.dto.vault;

import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class LearningItemDTO {
	private Long id;
	private LearningItemType itemType;
	private String sourceLanguageCode;
	private String targetLanguageCode;
	private String sourceText;
	private String translatedText;
	private String literalTranslation;
	private String contextSentence;
	private String usageNote;
	private String personalNote;
	private String audioUrl;
	private Boolean studyEnabled;
	private MasteryStatus masteryStatus;
	private Double easeFactor;
	private Integer intervalDays;
	private Integer repetitions;
	private Integer lapses;
	private LocalDateTime nextReviewAt;
	private LocalDateTime lastReviewedAt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
	private List<CollectionSummaryDTO> collections;
}
