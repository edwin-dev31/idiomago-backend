package com.linguanova.idiomago.service.srs;

import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.enums.ReviewRating;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SpacedRepetitionEngineTest {

	private final SpacedRepetitionEngine engine = new SpacedRepetitionEngine();
	private final LocalDateTime now = LocalDateTime.of(2026, 12, 20, 10, 0);

	@Test
	void calculate_goodProgression_followsSm2AndPromotesStatus() {
		// 1st review GOOD -> 1 day, LEARNING
		SrsCalculationResult r1 = engine.calculate(0, 0, 2.5, 0, ReviewRating.GOOD, now);
		assertEquals(1, r1.repetitions());
		assertEquals(1, r1.intervalDays());
		assertEquals(2.5, r1.easeFactor());
		assertEquals(MasteryStatus.LEARNING, r1.masteryStatus());
		assertEquals(now.plusDays(1), r1.nextReviewAt());

		// 2nd review GOOD -> 6 days, LEARNING
		SrsCalculationResult r2 = engine.calculate(r1.repetitions(), r1.intervalDays(), r1.easeFactor(), r1.lapses(), ReviewRating.GOOD, now);
		assertEquals(2, r2.repetitions());
		assertEquals(6, r2.intervalDays());
		assertEquals(MasteryStatus.LEARNING, r2.masteryStatus());

		// 3rd review GOOD -> round(6 * 2.5) = 15 days, REVIEWING
		SrsCalculationResult r3 = engine.calculate(r2.repetitions(), r2.intervalDays(), r2.easeFactor(), r2.lapses(), ReviewRating.GOOD, now);
		assertEquals(3, r3.repetitions());
		assertEquals(15, r3.intervalDays());
		assertEquals(MasteryStatus.REVIEWING, r3.masteryStatus());

		// 4th review GOOD -> round(15 * 2.5) = 38 days, MASTERED
		SrsCalculationResult r4 = engine.calculate(r3.repetitions(), r3.intervalDays(), r3.easeFactor(), r3.lapses(), ReviewRating.GOOD, now);
		assertEquals(4, r4.repetitions());
		assertEquals(38, r4.intervalDays());
		assertEquals(MasteryStatus.MASTERED, r4.masteryStatus());
	}

	@Test
	void calculate_again_resetsRepetitionsIncrementsLapsesAndRespectsMinEaseFactor() {
		SrsCalculationResult result = engine.calculate(4, 30, 1.4, 2, ReviewRating.AGAIN, now);

		assertEquals(0, result.repetitions());
		assertEquals(1, result.intervalDays());
		assertEquals(1.3, result.easeFactor());
		assertEquals(3, result.lapses());
		assertEquals(MasteryStatus.LEARNING, result.masteryStatus());
	}

	@Test
	void calculate_hard_appliesGentleIntervalAndLowersEase() {
		SrsCalculationResult result = engine.calculate(3, 10, 2.5, 0, ReviewRating.HARD, now);

		assertEquals(3, result.repetitions());
		assertEquals(12, result.intervalDays());
		assertEquals(2.35, result.easeFactor());
		assertEquals(MasteryStatus.REVIEWING, result.masteryStatus());
	}

	@Test
	void calculate_easy_boostsIntervalAndEaseFactor() {
		SrsCalculationResult firstEasy = engine.calculate(0, 0, 2.5, 0, ReviewRating.EASY, now);
		assertEquals(1, firstEasy.repetitions());
		assertEquals(4, firstEasy.intervalDays());
		assertEquals(2.65, firstEasy.easeFactor());

		SrsCalculationResult thirdEasy = engine.calculate(2, 10, 2.5, 0, ReviewRating.EASY, now);
		assertEquals(3, thirdEasy.repetitions());
		assertEquals(33, thirdEasy.intervalDays());
		assertEquals(MasteryStatus.MASTERED, thirdEasy.masteryStatus());
	}

	@Test
	void suggestExerciseMode_prefersClozeWhenContextContainsWord() {
		LearningItemEntity newItem = new LearningItemEntity();
		newItem.setMasteryStatus(MasteryStatus.NEW);
		assertEquals(ExerciseMode.FLASHCARD, engine.suggestExerciseMode(newItem));

		LearningItemEntity clozeItem = new LearningItemEntity();
		clozeItem.setMasteryStatus(MasteryStatus.LEARNING);
		clozeItem.setSourceText("look forward to");
		clozeItem.setContextSentence("I look forward to meeting you tomorrow.");
		assertEquals(ExerciseMode.CLOZE, engine.suggestExerciseMode(clozeItem));

		LearningItemEntity reviewingNoContext = new LearningItemEntity();
		reviewingNoContext.setMasteryStatus(MasteryStatus.REVIEWING);
		reviewingNoContext.setSourceText("apple");
		assertEquals(ExerciseMode.REVERSE_TRANSLATION, engine.suggestExerciseMode(reviewingNoContext));
	}
}
