package com.linguanova.idiomago.presentation.dto.vault;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BatchImportRowErrorDTO {
	private int row;
	private String sourceText;
	private String message;
}
