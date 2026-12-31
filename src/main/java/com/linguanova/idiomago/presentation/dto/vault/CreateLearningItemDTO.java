package com.linguanova.idiomago.presentation.dto.vault;

import com.linguanova.idiomago.util.enums.LearningItemType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CreateLearningItemDTO {

	private LearningItemType itemType = LearningItemType.WORD;

	@NotBlank(message = "Source language code is required")
	@Size(max = 15, message = "Source language code must be at most 15 characters")
	private String sourceLanguageCode;

	@NotBlank(message = "Target language code is required")
	@Size(max = 15, message = "Target language code must be at most 15 characters")
	private String targetLanguageCode;

	@NotBlank(message = "Source text is required")
	private String sourceText;

	@NotBlank(message = "Translated text is required")
	private String translatedText;

	private String literalTranslation;
	private String contextSentence;
	private String usageNote;
	private String personalNote;
	private Boolean studyEnabled = true;
	private List<Long> collectionIds;
}
