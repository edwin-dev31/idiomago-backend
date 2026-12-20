package com.linguanova.idiomago.presentation.dto.vault;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CollectionDTO {
	private Long id;
	private String name;
	private String description;
	private String color;
	private String icon;
	private long itemCount;
	private long dueCount;
	private LocalDateTime createdAt;
}
