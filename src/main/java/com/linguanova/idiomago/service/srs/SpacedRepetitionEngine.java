package com.linguanova.idiomago.service.srs;

import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.enums.ReviewRating;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

@Component
public class SpacedRepetitionEngine {

	public static final double DEFAULT_EASE_FACTOR = 2.5;
	public static final double MIN_EASE_FACTOR = 1.3;

	public SrsCalculationResult calculate(
			int currentRepetitions,
			int currentIntervalDays,
			double currentEaseFactor,
			int currentLapses,
			ReviewRating rating,
			LocalDateTime now) {

		double ef = currentEaseFactor > 0 ? currentEaseFactor : DEFAULT_EASE_FACTOR;
		int repetitions = Math.max(0, currentRepetitions);
		int interval = Math.max(0, currentIntervalDays);
		int lapses = Math.max(0, currentLapses);

		int newRepetitions;
		int newInterval;
		double newEaseFactor;
		int newLapses = lapses;

		switch (rating) {
			case AGAIN -> {
				newRepetitions = 0;
				newInterval = 1;
				newEaseFactor = Math.max(MIN_EASE_FACTOR, roundTwoDecimals(ef - 0.20));
				newLapses = lapses + 1;
			}
			case HARD -> {
				newRepetitions = Math.max(1, repetitions);
				newInterval = interval == 0 ? 1 : Math.max(1, (int) Math.round(interval * 1.2));
				newEaseFactor = Math.max(MIN_EASE_FACTOR, roundTwoDecimals(ef - 0.15));
			}
			case GOOD -> {
				newRepetitions = repetitions + 1;
				if (newRepetitions == 1) {
					newInterval = 1;
				} else if (newRepetitions == 2) {
					newInterval = 6;
				} else {
					newInterval = Math.max(1, (int) Math.round(interval * ef));
				}
				newEaseFactor = roundTwoDecimals(ef);
			}
			case EASY -> {
				newRepetitions = repetitions + 1;
				if (newRepetitions == 1) {
					newInterval = 4;
				} else if (newRepetitions == 2) {
					newInterval = 10;
				} else {
					newInterval = Math.max(1, (int) Math.round(interval * ef * 1.3));
				}
				newEaseFactor = roundTwoDecimals(ef + 0.15);
			}
			default -> throw new IllegalArgumentException("Unsupported rating: " + rating);
		}

		MasteryStatus newStatus = resolveMasteryStatus(rating, newInterval);
		LocalDateTime nextReviewAt = now.plusDays(newInterval);

		return new SrsCalculationResult(
			newRepetitions,
			newInterval,
			newEaseFactor,
			newLapses,
			newStatus,
			nextReviewAt
		);
	}

	public Map<ReviewRating, Integer> previewIntervals(LearningItemEntity item, LocalDateTime now) {
		Map<ReviewRating, Integer> previews = new EnumMap<>(ReviewRating.class);
		int reps = item.getRepetitions() != null ? item.getRepetitions() : 0;
		int interval = item.getIntervalDays() != null ? item.getIntervalDays() : 0;
		double ef = item.getEaseFactor() != null ? item.getEaseFactor() : DEFAULT_EASE_FACTOR;
		int lapses = item.getLapses() != null ? item.getLapses() : 0;

		for (ReviewRating rating : ReviewRating.values()) {
			previews.put(rating, calculate(reps, interval, ef, lapses, rating, now).intervalDays());
		}
		return previews;
	}

	public ExerciseMode suggestExerciseMode(LearningItemEntity item) {
		MasteryStatus status = item.getMasteryStatus() != null ? item.getMasteryStatus() : MasteryStatus.NEW;
		if (status == MasteryStatus.NEW) {
			return ExerciseMode.FLASHCARD;
		}
		if (hasClozeableContext(item)) {
			return ExerciseMode.CLOZE;
		}
		if (status == MasteryStatus.REVIEWING || status == MasteryStatus.MASTERED) {
			return ExerciseMode.REVERSE_TRANSLATION;
		}
		return ExerciseMode.FLASHCARD;
	}

	private boolean hasClozeableContext(LearningItemEntity item) {
		if (item.getContextSentence() == null || item.getSourceText() == null) {
			return false;
		}
		String context = item.getContextSentence().toLowerCase();
		String source = item.getSourceText().trim().toLowerCase();
		return !source.isEmpty() && context.contains(source) && context.length() > source.length() + 4;
	}

	private MasteryStatus resolveMasteryStatus(ReviewRating rating, int newIntervalDays) {
		if (rating == ReviewRating.AGAIN || newIntervalDays < 7) {
			return MasteryStatus.LEARNING;
		}
		if (newIntervalDays < 30) {
			return MasteryStatus.REVIEWING;
		}
		return MasteryStatus.MASTERED;
	}

	private double roundTwoDecimals(double value) {
		return Math.round(value * 100.0) / 100.0;
	}
}
