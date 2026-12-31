package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.vault.CollectionSummaryDTO;
import com.linguanova.idiomago.presentation.dto.vault.CreateLearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateLearningItemDTO;
import com.linguanova.idiomago.util.constants.SrsDefaults;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class LearningItemService {

	private final ILearningItemRepository itemRepository;
	private final ICollectionRepository collectionRepository;
	private final IUserRepository userRepository;

	public LearningItemService(
			ILearningItemRepository itemRepository,
			ICollectionRepository collectionRepository,
			IUserRepository userRepository) {
		this.itemRepository = itemRepository;
		this.collectionRepository = collectionRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Page<LearningItemDTO> findItems(
			Long userId,
			String query,
			String sourceLang,
			String targetLang,
			Long collectionId,
			LearningItemType itemType,
			MasteryStatus masteryStatus,
			Boolean studyEnabled,
			Pageable pageable) {

		Specification<LearningItemEntity> spec = (root, cq, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("user").get("id"), userId));

			if (query != null && !query.isBlank()) {
				String pattern = "%" + query.trim().toLowerCase() + "%";
				predicates.add(cb.or(
					cb.like(cb.lower(root.get("sourceText")), pattern),
					cb.like(cb.lower(root.get("translatedText")), pattern),
					cb.like(cb.lower(cb.coalesce(root.get("contextSentence"), "")), pattern),
					cb.like(cb.lower(cb.coalesce(root.get("personalNote"), "")), pattern)
				));
			}

			if (sourceLang != null && !sourceLang.isBlank()) {
				predicates.add(cb.equal(cb.lower(root.get("sourceLanguageCode")), sourceLang.trim().toLowerCase()));
			}

			if (targetLang != null && !targetLang.isBlank()) {
				predicates.add(cb.equal(cb.lower(root.get("targetLanguageCode")), targetLang.trim().toLowerCase()));
			}

			if (itemType != null) {
				predicates.add(cb.equal(root.get("itemType"), itemType));
			}

			if (masteryStatus != null) {
				predicates.add(cb.equal(root.get("masteryStatus"), masteryStatus));
			}

			if (studyEnabled != null) {
				predicates.add(cb.equal(root.get("studyEnabled"), studyEnabled));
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

		return itemRepository.findAll(spec, pageable).map(this::toDTO);
	}

	@Transactional(readOnly = true)
	public LearningItemDTO getById(Long userId, Long itemId) {
		LearningItemEntity entity = itemRepository.findByIdAndUserId(itemId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Learning item not found: " + itemId));
		return toDTO(entity);
	}

	@Transactional
	public LearningItemDTO create(Long userId, CreateLearningItemDTO dto) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

		LearningItemEntity entity = new LearningItemEntity();
		entity.setUser(user);
		entity.setItemType(dto.getItemType() != null ? dto.getItemType() : LearningItemType.WORD);
		entity.setSourceLanguageCode(dto.getSourceLanguageCode().trim().toLowerCase());
		entity.setTargetLanguageCode(dto.getTargetLanguageCode().trim().toLowerCase());
		entity.setSourceText(dto.getSourceText().trim());
		entity.setTranslatedText(dto.getTranslatedText().trim());
		entity.setLiteralTranslation(trimToNull(dto.getLiteralTranslation()));
		entity.setContextSentence(trimToNull(dto.getContextSentence()));
		entity.setUsageNote(trimToNull(dto.getUsageNote()));
		entity.setPersonalNote(trimToNull(dto.getPersonalNote()));

		boolean studyEnabled = dto.getStudyEnabled() == null || dto.getStudyEnabled();
		entity.setStudyEnabled(studyEnabled);
		entity.setMasteryStatus(MasteryStatus.NEW);
		entity.setEaseFactor(SrsDefaults.INITIAL_EASE_FACTOR);
		entity.setIntervalDays(SrsDefaults.INITIAL_INTERVAL_DAYS);
		entity.setRepetitions(SrsDefaults.INITIAL_REPETITIONS);
		entity.setLapses(SrsDefaults.INITIAL_LAPSES);
		if (studyEnabled) {
			entity.setNextReviewAt(LocalDateTime.now());
		}

		if (dto.getCollectionIds() != null && !dto.getCollectionIds().isEmpty()) {
			Set<CollectionEntity> collections = resolveUserCollections(userId, dto.getCollectionIds());
			entity.setCollections(collections);
		}

		LearningItemEntity saved = itemRepository.save(entity);
		return toDTO(saved);
	}

	@Transactional
	public LearningItemDTO update(Long userId, Long itemId, UpdateLearningItemDTO dto) {
		LearningItemEntity entity = itemRepository.findByIdAndUserId(itemId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Learning item not found: " + itemId));

		if (dto.getItemType() != null) {
			entity.setItemType(dto.getItemType());
		}
		if (dto.getSourceLanguageCode() != null && !dto.getSourceLanguageCode().isBlank()) {
			entity.setSourceLanguageCode(dto.getSourceLanguageCode().trim().toLowerCase());
		}
		if (dto.getTargetLanguageCode() != null && !dto.getTargetLanguageCode().isBlank()) {
			entity.setTargetLanguageCode(dto.getTargetLanguageCode().trim().toLowerCase());
		}
		entity.setSourceText(dto.getSourceText().trim());
		entity.setTranslatedText(dto.getTranslatedText().trim());
		entity.setLiteralTranslation(trimToNull(dto.getLiteralTranslation()));
		entity.setContextSentence(trimToNull(dto.getContextSentence()));
		entity.setUsageNote(trimToNull(dto.getUsageNote()));
		entity.setPersonalNote(trimToNull(dto.getPersonalNote()));

		if (dto.getStudyEnabled() != null) {
			entity.setStudyEnabled(dto.getStudyEnabled());
			if (dto.getStudyEnabled() && entity.getNextReviewAt() == null) {
				entity.setNextReviewAt(LocalDateTime.now());
			}
		}

		if (dto.getCollectionIds() != null) {
			Set<CollectionEntity> collections = resolveUserCollections(userId, dto.getCollectionIds());
			entity.setCollections(collections);
		}

		LearningItemEntity updated = itemRepository.save(entity);
		return toDTO(updated);
	}

	@Transactional
	public LearningItemDTO toggleStudy(Long userId, Long itemId, boolean studyEnabled) {
		LearningItemEntity entity = itemRepository.findByIdAndUserId(itemId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Learning item not found: " + itemId));

		entity.setStudyEnabled(studyEnabled);
		if (studyEnabled && entity.getNextReviewAt() == null) {
			entity.setNextReviewAt(LocalDateTime.now());
		}

		return toDTO(itemRepository.save(entity));
	}

	@Transactional
	public void delete(Long userId, Long itemId) {
		LearningItemEntity entity = itemRepository.findByIdAndUserId(itemId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Learning item not found: " + itemId));
		itemRepository.delete(entity);
	}

	public LearningItemDTO toDTO(LearningItemEntity entity) {
		LearningItemDTO dto = new LearningItemDTO();
		dto.setId(entity.getId());
		dto.setItemType(entity.getItemType());
		dto.setSourceLanguageCode(entity.getSourceLanguageCode());
		dto.setTargetLanguageCode(entity.getTargetLanguageCode());
		dto.setSourceText(entity.getSourceText());
		dto.setTranslatedText(entity.getTranslatedText());
		dto.setLiteralTranslation(entity.getLiteralTranslation());
		dto.setContextSentence(entity.getContextSentence());
		dto.setUsageNote(entity.getUsageNote());
		dto.setPersonalNote(entity.getPersonalNote());
		dto.setAudioUrl(entity.getAudioUrl());
		dto.setStudyEnabled(entity.getStudyEnabled());
		dto.setMasteryStatus(entity.getMasteryStatus());
		dto.setEaseFactor(entity.getEaseFactor());
		dto.setIntervalDays(entity.getIntervalDays());
		dto.setRepetitions(entity.getRepetitions());
		dto.setLapses(entity.getLapses());
		dto.setNextReviewAt(entity.getNextReviewAt());
		dto.setLastReviewedAt(entity.getLastReviewedAt());
		dto.setCreatedAt(entity.getCreatedAt());
		dto.setUpdatedAt(entity.getUpdatedAt());

		List<CollectionSummaryDTO> collectionSummaries = entity.getCollections().stream()
				.sorted(Comparator.comparing(CollectionEntity::getName, String.CASE_INSENSITIVE_ORDER))
				.map(c -> new CollectionSummaryDTO(c.getId(), c.getName(), c.getColor(), c.getIcon()))
				.toList();
		dto.setCollections(collectionSummaries);
		return dto;
	}

	private Set<CollectionEntity> resolveUserCollections(Long userId, List<Long> collectionIds) {
		if (collectionIds.isEmpty()) {
			return new HashSet<>();
		}
		List<CollectionEntity> found = collectionRepository.findByIdInAndUserId(collectionIds, userId);
		return new HashSet<>(found);
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
