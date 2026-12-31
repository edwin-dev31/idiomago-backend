package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningExpressionEntity;
import com.linguanova.idiomago.persistence.entity.learning.LearningSituationEntity;
import com.linguanova.idiomago.persistence.repository.learning.ILearningExpressionRepository;
import com.linguanova.idiomago.persistence.repository.learning.ILearningSituationRepository;
import com.linguanova.idiomago.presentation.dto.explore.*;
import com.linguanova.idiomago.util.enums.ExpressionRegister;
import com.linguanova.idiomago.util.enums.ExpressionType;
import com.linguanova.idiomago.util.exception.DuplicateResourceException;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LearningExploreService {

    private final ILearningSituationRepository situationRepository;
    private final ILearningExpressionRepository expressionRepository;

    public LearningExploreService(
            ILearningSituationRepository situationRepository,
            ILearningExpressionRepository expressionRepository) {
        this.situationRepository = situationRepository;
        this.expressionRepository = expressionRepository;
    }

    @Transactional(readOnly = true)
    public List<LearningSituationDTO> listSituations() {
        List<LearningSituationEntity> situations = situationRepository.findAllByOrderBySortOrderAscIdAsc();
        Map<Long, Map<ExpressionType, Long>> countsBySituation = new HashMap<>();

        for (Object[] row : expressionRepository.countGroupedBySituationAndType()) {
            Long situationId = ((Number) row[0]).longValue();
            ExpressionType type = (ExpressionType) row[1];
            long count = ((Number) row[2]).longValue();
            countsBySituation
                    .computeIfAbsent(situationId, k -> new EnumMap<>(ExpressionType.class))
                    .put(type, count);
        }

        return situations.stream()
                .map(s -> toSituationDTO(s, countsBySituation.getOrDefault(s.getId(), Map.of())))
                .toList();
    }

    @Transactional
    public LearningSituationDTO createSituation(CreateLearningSituationDTO dto) {
        String normalizedSlug = dto.slug().trim().toLowerCase();
        if (situationRepository.existsBySlug(normalizedSlug)) {
            throw new DuplicateResourceException("Situation slug already exists: " + normalizedSlug);
        }

        LearningSituationEntity entity = LearningSituationEntity.builder()
                .slug(normalizedSlug)
                .name(dto.name().trim())
                .description(dto.description().trim())
                .icon(blankToDefault(dto.icon(), "compass"))
                .sortOrder(dto.sortOrder() != null ? dto.sortOrder() : 0)
                .build();

        LearningSituationEntity saved = situationRepository.save(entity);
        return toSituationDTO(saved, Map.of());
    }

    @Transactional
    public LearningSituationDTO patchSituation(Long id, PatchLearningSituationDTO dto) {
        LearningSituationEntity entity = situationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Situation not found: " + id));

        if (dto.name() != null && !dto.name().isBlank()) {
            entity.setName(dto.name().trim());
        }
        if (dto.description() != null && !dto.description().isBlank()) {
            entity.setDescription(dto.description().trim());
        }
        if (dto.icon() != null && !dto.icon().isBlank()) {
            entity.setIcon(dto.icon().trim());
        }
        if (dto.sortOrder() != null) {
            entity.setSortOrder(dto.sortOrder());
        }

        LearningSituationEntity saved = situationRepository.save(entity);
        Map<ExpressionType, Long> counts = new EnumMap<>(ExpressionType.class);
        for (Object[] row : expressionRepository.countGroupedBySituationAndType()) {
            if (((Number) row[0]).longValue() == saved.getId()) {
                counts.put((ExpressionType) row[1], ((Number) row[2]).longValue());
            }
        }
        return toSituationDTO(saved, counts);
    }

    @Transactional(readOnly = true)
    public Page<LearningExpressionDTO> searchExpressions(
            String situationSlug,
            ExpressionType type,
            String baseVerb,
            String languageCode,
            String search,
            int page,
            int size) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);

        String slug = emptyToNull(situationSlug);
        String verb = emptyToNull(baseVerb);
        String lang = emptyToNull(languageCode);
        String term = emptyToNull(search);

        Specification<LearningExpressionEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (slug != null) {
                predicates.add(cb.equal(cb.lower(root.get("situation").get("slug")), slug.toLowerCase()));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (verb != null) {
                predicates.add(cb.equal(cb.lower(root.get("baseVerb")), verb.toLowerCase()));
            }
            if (lang != null) {
                predicates.add(cb.equal(cb.lower(root.get("languageCode")), lang.toLowerCase()));
            }
            if (term != null) {
                String pattern = "%" + term.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("expression")), pattern),
                        cb.like(cb.lower(root.get("meaningEs")), pattern),
                        cb.like(cb.lower(root.get("exampleSentence")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = Sort.by(
                Sort.Order.asc("situation.sortOrder"),
                Sort.Order.asc("type"),
                Sort.Order.asc("expression")
        );

        return expressionRepository.findAll(spec, PageRequest.of(safePage, safeSize, sort))
                .map(this::toExpressionDTO);
    }

    @Transactional(readOnly = true)
    public List<String> listBaseVerbs() {
        return expressionRepository.findDistinctBaseVerbs();
    }

    @Transactional
    public LearningExpressionDTO createExpression(CreateLearningExpressionDTO dto) {
        String slug = dto.situationSlug().trim().toLowerCase();
        LearningSituationEntity situation = situationRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Situation not found: " + slug));

        String lang = blankToDefault(dto.languageCode(), "en").toLowerCase();
        String expr = dto.expression().trim();

        if (expressionRepository.existsByLanguageCodeIgnoreCaseAndExpressionIgnoreCaseAndType(lang, expr, dto.type())) {
            throw new DuplicateResourceException("Expression already exists: " + expr + " (" + dto.type() + ")");
        }

        LearningExpressionEntity entity = LearningExpressionEntity.builder()
                .situation(situation)
                .type(dto.type())
                .languageCode(lang)
                .expression(expr)
                .baseVerb(normalizeOptionalLower(dto.baseVerb()))
                .meaningEs(dto.meaningEs().trim())
                .literalMeaning(emptyToNull(dto.literalMeaning()))
                .register(dto.register() != null ? dto.register() : ExpressionRegister.NEUTRAL)
                .exampleSentence(dto.exampleSentence().trim())
                .exampleTranslation(dto.exampleTranslation().trim())
                .nuanceNote(emptyToNull(dto.nuanceNote()))
                .audioUrl(emptyToNull(dto.audioUrl()))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        return toExpressionDTO(expressionRepository.save(entity));
    }

    @Transactional
    public LearningExpressionDTO patchExpression(Long id, PatchLearningExpressionDTO dto) {
        LearningExpressionEntity entity = expressionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expression not found: " + id));

        if (dto.situationSlug() != null && !dto.situationSlug().isBlank()) {
            String slug = dto.situationSlug().trim().toLowerCase();
            LearningSituationEntity situation = situationRepository.findBySlug(slug)
                    .orElseThrow(() -> new ResourceNotFoundException("Situation not found: " + slug));
            entity.setSituation(situation);
        }
        if (dto.type() != null) {
            entity.setType(dto.type());
        }
        if (dto.languageCode() != null && !dto.languageCode().isBlank()) {
            entity.setLanguageCode(dto.languageCode().trim().toLowerCase());
        }
        if (dto.expression() != null && !dto.expression().isBlank()) {
            entity.setExpression(dto.expression().trim());
        }
        if (dto.baseVerb() != null) {
            entity.setBaseVerb(normalizeOptionalLower(dto.baseVerb()));
        }
        if (dto.meaningEs() != null && !dto.meaningEs().isBlank()) {
            entity.setMeaningEs(dto.meaningEs().trim());
        }
        if (dto.literalMeaning() != null) {
            entity.setLiteralMeaning(emptyToNull(dto.literalMeaning()));
        }
        if (dto.register() != null) {
            entity.setRegister(dto.register());
        }
        if (dto.exampleSentence() != null && !dto.exampleSentence().isBlank()) {
            entity.setExampleSentence(dto.exampleSentence().trim());
        }
        if (dto.exampleTranslation() != null && !dto.exampleTranslation().isBlank()) {
            entity.setExampleTranslation(dto.exampleTranslation().trim());
        }
        if (dto.nuanceNote() != null) {
            entity.setNuanceNote(emptyToNull(dto.nuanceNote()));
        }
        if (dto.audioUrl() != null) {
            entity.setAudioUrl(emptyToNull(dto.audioUrl()));
        }

        entity.setUpdatedAt(LocalDateTime.now());
        return toExpressionDTO(expressionRepository.save(entity));
    }

    private LearningSituationDTO toSituationDTO(LearningSituationEntity s, Map<ExpressionType, Long> counts) {
        long pv = counts.getOrDefault(ExpressionType.PHRASAL_VERB, 0L);
        long idioms = counts.getOrDefault(ExpressionType.IDIOM, 0L);
        long vocab = counts.getOrDefault(ExpressionType.VOCABULARY, 0L);
        long ff = counts.getOrDefault(ExpressionType.FALSE_FRIEND, 0L);
        return new LearningSituationDTO(
                s.getId(),
                s.getSlug(),
                s.getName(),
                s.getDescription(),
                s.getIcon(),
                s.getSortOrder(),
                pv + idioms + vocab + ff,
                pv,
                idioms,
                vocab,
                ff
        );
    }

    private LearningExpressionDTO toExpressionDTO(LearningExpressionEntity e) {
        return new LearningExpressionDTO(
                e.getId(),
                e.getSituation().getId(),
                e.getSituation().getSlug(),
                e.getSituation().getName(),
                e.getType(),
                e.getLanguageCode(),
                e.getExpression(),
                e.getBaseVerb(),
                e.getMeaningEs(),
                e.getLiteralMeaning(),
                e.getRegister(),
                e.getExampleSentence(),
                e.getExampleTranslation(),
                e.getNuanceNote(),
                e.getAudioUrl()
        );
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static String blankToDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private static String normalizeOptionalLower(String value) {
        String clean = emptyToNull(value);
        return clean == null ? null : clean.toLowerCase();
    }
}
