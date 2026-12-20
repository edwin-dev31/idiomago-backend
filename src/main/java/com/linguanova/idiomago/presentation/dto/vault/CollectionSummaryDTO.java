package com.linguanova.idiomago.presentation.dto.vault;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CollectionSummaryDTO {
	private Long id;
	private String name;
	private String color;
	private String icon;
}
