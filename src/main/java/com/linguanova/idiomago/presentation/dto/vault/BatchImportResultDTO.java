package com.linguanova.idiomago.presentation.dto.vault;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BatchImportResultDTO {
	private int totalRows;
	private int importedCount;
	private int skippedDuplicatesCount;
	private int errorCount;
	private List<String> createdCollections = new ArrayList<>();
	private List<BatchImportRowErrorDTO> errors = new ArrayList<>();
	private List<LearningItemDTO> items = new ArrayList<>();
}
