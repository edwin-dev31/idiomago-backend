package com.linguanova.idiomago.presentation.dto.vault;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateCollectionDTO {

	@NotBlank(message = "Collection name is required")
	@Size(max = 100, message = "Collection name must be at most 100 characters")
	private String name;

	@Size(max = 255, message = "Description must be at most 255 characters")
	private String description;

	@Size(max = 20, message = "Color must be at most 20 characters")
	private String color;

	@Size(max = 40, message = "Icon must be at most 40 characters")
	private String icon;
}
