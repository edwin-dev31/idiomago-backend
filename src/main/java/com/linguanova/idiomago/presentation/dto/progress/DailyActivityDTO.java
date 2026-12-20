package com.linguanova.idiomago.presentation.dto.progress;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DailyActivityDTO {
	private LocalDate date;
	private long reviewsCount;
	private long masteredCount;
}
