package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningSceneEntity;
import com.linguanova.idiomago.persistence.repository.learning.ILearningSceneRepository;
import com.linguanova.idiomago.presentation.dto.scenes.LearningSceneDTO;
import com.linguanova.idiomago.presentation.dto.scenes.SceneHighlightDTO;
import com.linguanova.idiomago.presentation.dto.scenes.SceneLineDTO;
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

import java.util.ArrayList;
import java.util.List;

@Service
public class LearningSceneService {

    private static final Logger log = LoggerFactory.getLogger(LearningSceneService.class);

    private final ILearningSceneRepository sceneRepository;
    private final JsonMapper jsonMapper;

    public LearningSceneService(ILearningSceneRepository sceneRepository, JsonMapper jsonMapper) {
        this.sceneRepository = sceneRepository;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public List<LearningSceneDTO> listScenes(String situationSlug, String level) {
        String cleanSituation = (situationSlug == null || situationSlug.isBlank()) ? null : situationSlug.trim().toLowerCase();
        String cleanLevel = (level == null || level.isBlank()) ? null : level.trim().toUpperCase();

        Specification<LearningSceneEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cleanSituation != null) {
                predicates.add(cb.equal(cb.lower(root.get("situation").get("slug")), cleanSituation));
            }
            if (cleanLevel != null) {
                predicates.add(cb.equal(cb.upper(root.get("level")), cleanLevel));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return sceneRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public LearningSceneDTO getSceneBySlug(String slug) {
        LearningSceneEntity entity = sceneRepository.findBySlug(slug.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Learning scene not found: " + slug));
        return toDTO(entity);
    }

    private LearningSceneDTO toDTO(LearningSceneEntity entity) {
        return new LearningSceneDTO(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getLevel(),
                entity.getSceneType(),
                entity.getSummary(),
                entity.getLanguageCode(),
                entity.getSituation().getId(),
                entity.getSituation().getSlug(),
                entity.getSituation().getName(),
                parseLines(entity.getLinesJson())
        );
    }

    private List<SceneLineDTO> parseLines(String linesJson) {
        List<SceneLineDTO> result = new ArrayList<>();
        if (linesJson == null || linesJson.isBlank()) {
            return result;
        }
        try {
            JsonNode array = jsonMapper.readTree(linesJson);
            if (!array.isArray()) {
                return result;
            }
            for (JsonNode item : array) {
                String speaker = textOrEmpty(item, "speaker");
                String text = textOrEmpty(item, "text");
                String translation = textOrEmpty(item, "translation");
                List<SceneHighlightDTO> highlights = new ArrayList<>();
                JsonNode hlArray = item.path("highlights");
                if (hlArray.isArray()) {
                    for (JsonNode hl : hlArray) {
                        String hlText = textOrEmpty(hl, "text");
                        String meaningEs = textOrEmpty(hl, "meaningEs");
                        String nuance = textOrEmpty(hl, "nuance");
                        if (!hlText.isEmpty()) {
                            highlights.add(new SceneHighlightDTO(hlText, meaningEs, nuance));
                        }
                    }
                }
                result.add(new SceneLineDTO(speaker, text, translation, highlights));
            }
        } catch (Exception e) {
            log.warn("Failed to parse scene lines JSON: {}", e.getMessage());
        }
        return result;
    }

    private static String textOrEmpty(JsonNode node, String field) {
        JsonNode child = node.path(field);
        return child.isString() ? child.asString() : "";
    }
}
