package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.vault.ReviewLogEntity;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.vault.IReviewLogRepository;
import com.linguanova.idiomago.presentation.dto.practice.PracticeQueueItemDTO;
import com.linguanova.idiomago.presentation.dto.practice.PracticeQueueResponseDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewRequestDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewResponseDTO;
import com.linguanova.idiomago.service.srs.SpacedRepetitionEngine;
import com.linguanova.idiomago.service.srs.SrsCalculationResult;
import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class PracticeService {

	private static final int DEFAULT_NEW_ITEMS_CAP = 10;

	private final ILearningItemRepository itemRepository;
	private final IReviewLogRepository reviewLogRepository;
	private final LearningItemService learningItemService;
	private final SpacedRepetitionEngine srsEngine;

	public PracticeService(
			ILearningItemRepository itemRepository,
			IReviewLogRepository reviewLogRepository,
			LearningItemService learningItemService,
			SpacedRepetitionEngine srsEngine) {
		this.itemRepository = itemRepository;
		this.reviewLogRepository = reviewLogRepository;
		this.learningItemService = learningItemService;
		this.srsEngine = srsEngine;
	}

	@Transactional(readOnly = true)
	public PracticeQueueResponseDTO getDailyQueue(
			Long userId,
			Long collectionId,
			String sourceLang,
			int limit,
			boolean includeNew) {

		LocalDateTime now = LocalDateTime.now();
		int safeLimit = Math.min(Math.max(limit, 1), 100);

		Specification<LearningItemEntity> dueSpec = buildQueueSpec(userId, collectionId, sourceLang, false, now);
		long totalDue = itemRepository.count(dueSpec);
		List<LearningItemEntity> dueItems = itemRepository.findAll(
				dueSpec,
				PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.ASC, "nextReviewAt"))
		).getContent();

		List<LearningItemEntity> combined = new ArrayList<>(dueItems);

		long totalNew = 0;
		if (includeNew) {
			Specification<LearningItemEntity> newSpec = buildQueueSpec(userId, collectionId, sourceLang, true, now);
			totalNew = itemRepository.count(newSpec);
			int remaining = Math.min(safeLimit - combined.size(), DEFAULT_NEW_ITEMS_CAP);
			if (remaining > 0) {
				List<LearningItemEntity> newItems = itemRepository.findAll(
						newSpec,
						PageRequest.of(0, remaining, Sort.by(Sort.Direction.ASC, "createdAt"))
				).getContent();
				combined.addAll(newItems);
			}
		}

		List<PracticeQueueItemDTO> queueItems = combined.stream()
				.map(item -> toQueueItem(item, now))
				.toList();

		return new PracticeQueueResponseDTO(totalDue, totalNew, queueItems);
	}

	@Transactional(readOnly = true)
	public List<PracticeQueueItemDTO> getDifficultItems(Long userId, int limit) {
		LocalDateTime now = LocalDateTime.now();
		int safeLimit = Math.min(Math.max(limit, 1), 50);
		return itemRepository.findDifficultItems(userId, PageRequest.of(0, safeLimit)).stream()
				.map(item -> toQueueItem(item, now))
				.toList();
	}

	@Transactional
	public SubmitReviewResponseDTO submitReview(Long userId, SubmitReviewRequestDTO request) {
		LearningItemEntity item = itemRepository.findByIdAndUserId(request.getLearningItemId(), userId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Learning item not found: " + request.getLearningItemId()));

		LocalDateTime now = LocalDateTime.now();
		MasteryStatus previousStatus = item.getMasteryStatus();
		int previousInterval = item.getIntervalDays() != null ? item.getIntervalDays() : 0;

		SrsCalculationResult result = srsEngine.calculate(
				item.getRepetitions() != null ? item.getRepetitions() : 0,
				previousInterval,
				item.getEaseFactor() != null ? item.getEaseFactor() : SpacedRepetitionEngine.DEFAULT_EASE_FACTOR,
				item.getLapses() != null ? item.getLapses() : 0,
				request.getRating(),
				now
		);

		item.setRepetitions(result.repetitions());
		item.setIntervalDays(result.intervalDays());
		item.setEaseFactor(result.easeFactor());
		item.setLapses(result.lapses());
		item.setMasteryStatus(result.masteryStatus());
		item.setNextReviewAt(result.nextReviewAt());
		item.setLastReviewedAt(now);
		itemRepository.save(item);

		ReviewLogEntity log = new ReviewLogEntity();
		log.setUser(item.getUser());
		log.setLearningItem(item);
		log.setExerciseMode(request.getExerciseMode() != null ? request.getExerciseMode() : ExerciseMode.FLASHCARD);
		log.setRating(request.getRating());
		log.setPreviousIntervalDays(previousInterval);
		log.setNewIntervalDays(result.intervalDays());
		log.setPreviousStatus(previousStatus);
		log.setNewStatus(result.masteryStatus());
		log.setReviewedAt(now);
		reviewLogRepository.save(log);

		return new SubmitReviewResponseDTO(
				item.getId(),
				previousStatus,
				result.masteryStatus(),
				result.intervalDays(),
				result.easeFactor(),
				result.nextReviewAt()
		);
	}

	private PracticeQueueItemDTO toQueueItem(LearningItemEntity item, LocalDateTime now) {
		return new PracticeQueueItemDTO(
				learningItemService.toDTO(item),
				srsEngine.suggestExerciseMode(item),
				srsEngine.previewIntervals(item, now)
		);
	}

	private Specification<LearningItemEntity> buildQueueSpec(
			Long userId,
			Long collectionId,
			String sourceLang,
			boolean onlyNew,
			LocalDateTime now) {
		return (root, cq, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("user").get("id"), userId));
			predicates.add(cb.isTrue(root.get("studyEnabled")));

			if (onlyNew) {
				predicates.add(cb.equal(root.get("masteryStatus"), MasteryStatus.NEW));
			} else {
				predicates.add(cb.notEqual(root.get("masteryStatus"), MasteryStatus.NEW));
				predicates.add(cb.isNotNull(root.get("nextReviewAt")));
				predicates.add(cb.lessThanOrEqualTo(root.get("nextReviewAt"), now));
			}

			if (sourceLang != null && !sourceLang.isBlank()) {
				predicates.add(cb.equal(cb.lower(root.get("sourceLanguageCode")), sourceLang.trim().toLowerCase()));
			}

			if (collectionId != null) {
				Join<LearningItemEntity, CollectionEntity> join = root.join("collections");
				predicates.add(cb.equal(join.get("id"), collectionId));
				if (cq != null) {
					cq.distinct(true);
				}
			}

			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}
}
