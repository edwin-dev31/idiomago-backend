package com.linguanova.idiomago.service.impl.learning;

import com.linguanova.idiomago.persistence.entity.learning.LearningSceneEntity;
import com.linguanova.idiomago.persistence.entity.learning.LearningSituationEntity;
import com.linguanova.idiomago.persistence.repository.learning.ILearningSceneRepository;
import com.linguanova.idiomago.presentation.dto.scenes.LearningSceneDTO;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningSceneServiceTest {

    @Mock
    private ILearningSceneRepository sceneRepository;

    private LearningSceneService sceneService;

    @BeforeEach
    void setUp() {
        sceneService = new LearningSceneService(sceneRepository, JsonMapper.builder().build());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listScenes_parsesLinesAndHighlights() {
        LearningSituationEntity travel = LearningSituationEntity.builder()
                .id(1L)
                .slug("travel")
                .name("Viajes y aeropuerto")
                .description("Viajes")
                .build();

        LearningSceneEntity scene = LearningSceneEntity.builder()
                .id(10L)
                .situation(travel)
                .slug("airport-boarding")
                .title("Check-in")
                .level("B1")
                .sceneType("DIALOGUE")
                .summary("Escena en aeropuerto")
                .languageCode("en")
                .linesJson("""
                        [
                          {
                            "speaker": "Sofia",
                            "text": "Did you check in?",
                            "translation": "¿Ya te registraste?",
                            "highlights": [
                              {"text": "check in", "meaningEs": "registrarse", "nuance": "Para vuelos u hoteles."}
                            ]
                          }
                        ]
                        """)
                .build();

        when(sceneRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(scene));

        List<LearningSceneDTO> result = sceneService.listScenes("travel", "B1");

        assertEquals(1, result.size());
        LearningSceneDTO dto = result.get(0);
        assertEquals("airport-boarding", dto.slug());
        assertEquals("travel", dto.situationSlug());
        assertEquals(1, dto.lines().size());
        assertEquals("Sofia", dto.lines().get(0).speaker());
        assertEquals(1, dto.lines().get(0).highlights().size());
        assertEquals("check in", dto.lines().get(0).highlights().get(0).text());
    }

    @Test
    void getSceneBySlug_throwsNotFoundWhenMissing() {
        when(sceneRepository.findBySlug("missing")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> sceneService.getSceneBySlug("missing"));
    }
}
