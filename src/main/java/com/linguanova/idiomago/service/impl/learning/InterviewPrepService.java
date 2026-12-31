package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.words.OpenAIService;
import com.linguanova.idiomago.persistence.entity.learning.InterviewActivityEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.learning.UserInterviewProgressEntity;
import com.linguanova.idiomago.persistence.repository.learning.IInterviewActivityRepository;
import com.linguanova.idiomago.persistence.repository.learning.IUserInterviewProgressRepository;
import com.linguanova.idiomago.presentation.dto.interview.*;
import com.linguanova.idiomago.util.constants.LanguageDefaults;
import com.linguanova.idiomago.util.enums.interview.InterviewCategory;
import com.linguanova.idiomago.util.enums.interview.InterviewRoleFocus;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InterviewPrepService {

    private static final Logger log = LoggerFactory.getLogger(InterviewPrepService.class);
    private static final List<String> CATEGORY_ORDER = java.util.Arrays.stream(InterviewCategory.values())
            .map(Enum::name)
            .toList();

    private final IInterviewActivityRepository activityRepository;
    private final IUserInterviewProgressRepository progressRepository;
    private final AuthenticatedUserService authenticatedUserService;
    private final OpenAIService openAIService;
    private final JsonMapper jsonMapper;

    public InterviewPrepService(
            IInterviewActivityRepository activityRepository,
            IUserInterviewProgressRepository progressRepository,
            AuthenticatedUserService authenticatedUserService,
            OpenAIService openAIService,
            JsonMapper jsonMapper) {
        this.activityRepository = activityRepository;
        this.progressRepository = progressRepository;
        this.authenticatedUserService = authenticatedUserService;
        this.openAIService = openAIService;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public InterviewHubResponseDTO getHub(
            String roleFocus,
            String category,
            String activityType,
            String languageCode) {
        UserEntity user = authenticatedUserService.getCurrentUser();

        List<InterviewActivityEntity> allActivities = activityRepository.findAll(
                Sort.by(Sort.Direction.ASC, "sortOrder", "id")
        );

        Map<Long, UserInterviewProgressEntity> progressByActivityId = new HashMap<>();
        for (UserInterviewProgressEntity p : progressRepository.findByUserId(user.getId())) {
            progressByActivityId.put(p.getActivity().getId(), p);
        }

        // Compute global & per-category progress across all activities
        Map<String, int[]> catTotals = new LinkedHashMap<>();
        for (String cat : CATEGORY_ORDER) {
            catTotals.put(cat, new int[]{0, 0});
        }
        int completedCount = 0;
        int scoreSum = 0;
        int scoredItems = 0;

        for (InterviewActivityEntity act : allActivities) {
            int[] pair = catTotals.computeIfAbsent(act.getCategory(), k -> new int[]{0, 0});
            pair[0] += 1;
            UserInterviewProgressEntity p = progressByActivityId.get(act.getId());
            if (p != null && Boolean.TRUE.equals(p.getCompleted())) {
                pair[1] += 1;
                completedCount += 1;
            }
            if (p != null && p.getAttempts() > 0) {
                scoreSum += p.getBestScore();
                scoredItems += 1;
            }
        }

        List<CategoryProgressDTO> progressByCategory = catTotals.entrySet().stream()
                .map(e -> new CategoryProgressDTO(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();

        // Filter activities dynamically using JpaSpecificationExecutor (safe on PostgreSQL)
        String cleanRole = normalizeUpper(roleFocus);
        String cleanCategory = normalizeUpper(category);
        String cleanType = normalizeUpper(activityType);
        String cleanLang = (languageCode == null || languageCode.isBlank()) ? null : languageCode.trim().toLowerCase();

        Specification<InterviewActivityEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cleanRole != null && !LanguageDefaults.FILTER_ALL.equals(cleanRole)) {
                // When filtering by BACKEND/FRONTEND/FULLSTACK, include GENERAL activities too
                predicates.add(root.get("roleFocus").in(cleanRole, InterviewRoleFocus.GENERAL.name()));
            }
            if (cleanCategory != null && !LanguageDefaults.FILTER_ALL.equals(cleanCategory)) {
                predicates.add(cb.equal(cb.upper(root.get("category")), cleanCategory));
            }
            if (cleanType != null && !LanguageDefaults.FILTER_ALL.equals(cleanType)) {
                predicates.add(cb.equal(cb.upper(root.get("activityType")), cleanType));
            }
            if (cleanLang != null) {
                predicates.add(cb.equal(cb.lower(root.get("languageCode")), cleanLang));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        List<InterviewActivityDTO> filteredDtos = activityRepository
                .findAll(spec, Sort.by(Sort.Direction.ASC, "sortOrder", "id"))
                .stream()
                .map(a -> toDTO(a, progressByActivityId.get(a.getId())))
                .toList();

        int avgScore = scoredItems > 0 ? Math.round((float) scoreSum / scoredItems) : 0;

        return new InterviewHubResponseDTO(
                allActivities.size(),
                completedCount,
                avgScore,
                progressByCategory,
                filteredDtos
        );
    }

    @Transactional
    public InterviewActivityDTO completeActivity(String slug, CompleteInterviewActivityRequestDTO request) {
        UserEntity user = authenticatedUserService.getCurrentUser();
        InterviewActivityEntity activity = activityRepository.findBySlug(slug.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Interview activity not found: " + slug));

        int clampedScore = Math.max(0, Math.min(100, request.score()));

        UserInterviewProgressEntity progress = progressRepository
                .findByUserIdAndActivityId(user.getId(), activity.getId())
                .orElseGet(() -> UserInterviewProgressEntity.builder()
                        .user(user)
                        .activity(activity)
                        .completed(false)
                        .bestScore(0)
                        .attempts(0)
                        .build());

        progress.setAttempts(progress.getAttempts() + 1);
        progress.setBestScore(Math.max(progress.getBestScore(), clampedScore));
        if (request.userAnswer() != null && !request.userAnswer().isBlank()) {
            progress.setLastAnswer(request.userAnswer().trim());
        }
        progress.setUpdatedAt(LocalDateTime.now());
        if (clampedScore >= 60 && !Boolean.TRUE.equals(progress.getCompleted())) {
            progress.setCompleted(true);
            progress.setCompletedAt(LocalDateTime.now());
        }

        UserInterviewProgressEntity saved = progressRepository.save(progress);
        return toDTO(activity, saved);
    }

    public EvaluateInterviewAnswerResponseDTO evaluateAnswer(EvaluateInterviewAnswerRequestDTO request) {
        authenticatedUserService.getCurrentUser();
        return openAIService.evaluateInterviewAnswer(request);
    }

    private InterviewActivityDTO toDTO(InterviewActivityEntity entity, UserInterviewProgressEntity progress) {
        List<String> options = new ArrayList<>();
        String correctAnswer = null;
        List<String> wordBank = new ArrayList<>();
        List<InterviewVocabDTO> keyVocab = new ArrayList<>();

        try {
            if (entity.getPayloadJson() != null && !entity.getPayloadJson().isBlank()) {
                JsonNode root = jsonMapper.readTree(entity.getPayloadJson());
                options = readStringArray(root.path("options"));
                JsonNode correctNode = root.path("correctAnswer");
                if (correctNode.isString()) {
                    correctAnswer = correctNode.asString();
                }
                wordBank = readStringArray(root.path("wordBank"));
                JsonNode vocabNode = root.path("keyVocab");
                if (vocabNode.isArray()) {
                    for (JsonNode item : vocabNode) {
                        String expr = item.path("expression").isString() ? item.path("expression").asString() : "";
                        String meaning = item.path("meaningEs").isString() ? item.path("meaningEs").asString() : "";
                        if (!expr.isEmpty() && !meaning.isEmpty()) {
                            keyVocab.add(new InterviewVocabDTO(expr, meaning));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse interview activity payload for '{}': {}", entity.getSlug(), e.getMessage());
        }

        boolean completed = progress != null && Boolean.TRUE.equals(progress.getCompleted());
        int bestScore = progress != null ? progress.getBestScore() : 0;
        int attempts = progress != null ? progress.getAttempts() : 0;
        LocalDateTime completedAt = progress != null ? progress.getCompletedAt() : null;

        return new InterviewActivityDTO(
                entity.getId(),
                entity.getSlug(),
                entity.getDomain(),
                entity.getRoleFocus(),
                entity.getCategory(),
                entity.getActivityType(),
                entity.getLevel(),
                entity.getLanguageCode(),
                entity.getNativeLanguageCode(),
                entity.getTitle(),
                entity.getPromptEs(),
                entity.getPromptTarget(),
                entity.getSampleAnswer(),
                entity.getSampleAnswerEs(),
                entity.getTipEs(),
                options,
                correctAnswer,
                wordBank,
                keyVocab,
                completed,
                bestScore,
                attempts,
                completedAt
        );
    }

    private static List<String> readStringArray(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                if (item.isString() && !item.asString().isBlank()) {
                    list.add(item.asString());
                }
            }
        }
        return list;
    }

    private static String normalizeUpper(String value) {
        return (value == null || value.isBlank()) ? null : value.trim().toUpperCase();
    }
}
