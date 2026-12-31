package com.linguanova.idiomago.service.srs;

import com.linguanova.idiomago.util.enums.MasteryStatus;

import java.time.LocalDateTime;

public record SrsCalculationResult(
	int repetitions,
	int intervalDays,
	double easeFactor,
	int lapses,
	MasteryStatus masteryStatus,
	LocalDateTime nextReviewAt
) {}
