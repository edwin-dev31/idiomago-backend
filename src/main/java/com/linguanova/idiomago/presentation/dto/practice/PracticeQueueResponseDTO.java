package com.linguanova.idiomago.presentation.dto.practice;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PracticeQueueResponseDTO {
	private long dueCount;
	private long newCount;
	private List<PracticeQueueItemDTO> items;
}
