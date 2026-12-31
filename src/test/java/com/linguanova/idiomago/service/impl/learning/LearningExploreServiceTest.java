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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningExploreServiceTest {

    @Mock
    private ILearningSituationRepository situationRepository;

    @Mock
    private ILearningExpressionRepository expressionRepository;

    @InjectMocks
    private LearningExploreService service;

    @Test
    void listSituations_aggregatesCountsByType() {
        LearningSituationEntity travel = LearningSituationEntity.builder()
                .id(1L).slug("travel").name("Viajes").description("Vuelos y hoteles").icon("plane").sortOrder(2).build();
        when(situationRepository.findAllByOrderBySortOrderAscIdAsc()).thenReturn(List.of(travel));
        when(expressionRepository.countGroupedBySituationAndType()).thenReturn(List.of(
                new Object[]{1L, ExpressionType.PHRASAL_VERB, 5L},
                new Object[]{1L, ExpressionType.IDIOM, 4L},
                new Object[]{1L, ExpressionType.FALSE_FRIEND, 2L}
        ));

        List<LearningSituationDTO> result = service.listSituations();

        assertEquals(1, result.size());
        assertEquals(11L, result.get(0).totalCount());
        assertEquals(5L, result.get(0).phrasalVerbCount());
        assertEquals(4L, result.get(0).idiomCount());
        assertEquals(0L, result.get(0).vocabularyCount());
        assertEquals(2L, result.get(0).falseFriendCount());
    }

    @Test
    void createExpression_savesNewExpression() {
        LearningSituationEntity work = LearningSituationEntity.builder()
                .id(4L).slug("work").name("Trabajo").description("Reuniones").icon("briefcase").sortOrder(4).build();
        when(situationRepository.findBySlug("work")).thenReturn(Optional.of(work));
        when(expressionRepository.existsByLanguageCodeIgnoreCaseAndExpressionIgnoreCaseAndType("en", "follow up", ExpressionType.PHRASAL_VERB))
                .thenReturn(false);
        when(expressionRepository.save(any(LearningExpressionEntity.class))).thenAnswer(inv -> {
            LearningExpressionEntity e = inv.getArgument(0);
            e.setId(100L);
            return e;
        });

        CreateLearningExpressionDTO dto = new CreateLearningExpressionDTO(
                "work", ExpressionType.PHRASAL_VERB, "en", "follow up", "follow",
                "hacer seguimiento", "seguir arriba", ExpressionRegister.FORMAL,
                "Let's follow up tomorrow.", "Hagamos seguimiento mañana.", "Útil en correos.", null
        );

        LearningExpressionDTO created = service.createExpression(dto);

        assertEquals(100L, created.id());
        assertEquals("work", created.situationSlug());
        assertEquals("follow up", created.expression());
        assertEquals("follow", created.baseVerb());
    }

    @Test
    void createExpression_rejectsDuplicate() {
        LearningSituationEntity work = LearningSituationEntity.builder()
                .id(4L).slug("work").name("Trabajo").description("Reuniones").icon("briefcase").sortOrder(4).build();
        when(situationRepository.findBySlug("work")).thenReturn(Optional.of(work));
        when(expressionRepository.existsByLanguageCodeIgnoreCaseAndExpressionIgnoreCaseAndType("en", "follow up", ExpressionType.PHRASAL_VERB))
                .thenReturn(true);

        CreateLearningExpressionDTO dto = new CreateLearningExpressionDTO(
                "work", ExpressionType.PHRASAL_VERB, "en", "follow up", "follow",
                "hacer seguimiento", null, null, "Example", "Ejemplo", null, null
        );

        assertThrows(DuplicateResourceException.class, () -> service.createExpression(dto));
    }

    @Test
    void patchExpression_updatesOnlyProvidedFields() {
        LearningSituationEntity work = LearningSituationEntity.builder()
                .id(4L).slug("work").name("Trabajo").description("Reuniones").icon("briefcase").sortOrder(4).build();
        LearningExpressionEntity existing = LearningExpressionEntity.builder()
                .id(10L)
                .situation(work)
                .type(ExpressionType.IDIOM)
                .languageCode("en")
                .expression("call it a day")
                .meaningEs("terminar la jornada")
                .register(ExpressionRegister.CASUAL)
                .exampleSentence("Let's call it a day.")
                .exampleTranslation("Terminemos por hoy.")
                .build();

        when(expressionRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(expressionRepository.save(any(LearningExpressionEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        PatchLearningExpressionDTO patch = new PatchLearningExpressionDTO(
                null, null, null, null, null,
                "dar por terminada la jornada", null, null, null, null,
                "Nota actualizada", "https://cdn.example.com/audio/call-it-a-day.mp3"
        );

        LearningExpressionDTO updated = service.patchExpression(10L, patch);

        assertEquals("call it a day", updated.expression());
        assertEquals("dar por terminada la jornada", updated.meaningEs());
        assertEquals("Nota actualizada", updated.nuanceNote());
        assertEquals("https://cdn.example.com/audio/call-it-a-day.mp3", updated.audioUrl());
    }

    @Test
    void patchExpression_throwsWhenNotFound() {
        when(expressionRepository.findById(999L)).thenReturn(Optional.empty());
        PatchLearningExpressionDTO patch = new PatchLearningExpressionDTO(
                null, null, null, null, null, "nuevo", null, null, null, null, null, null
        );
        assertThrows(ResourceNotFoundException.class, () -> service.patchExpression(999L, patch));
    }

    @Test
    void searchExpressions_delegatesWithNormalizedFilters() {
        LearningSituationEntity home = LearningSituationEntity.builder()
                .id(1L).slug("home").name("Hogar").description("Casa").icon("home").sortOrder(1).build();
        LearningExpressionEntity entity = LearningExpressionEntity.builder()
                .id(1L).situation(home).type(ExpressionType.VOCABULARY).languageCode("en")
                .expression("countertop").meaningEs("mesón de cocina").register(ExpressionRegister.NEUTRAL)
                .exampleSentence("On the countertop.").exampleTranslation("En el mesón.").build();

        when(expressionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entity)));

        Page<LearningExpressionDTO> page = service.searchExpressions(" home ", ExpressionType.VOCABULARY, " ", "", "counter", 0, 20);

        assertEquals(1, page.getTotalElements());
        assertEquals("countertop", page.getContent().get(0).expression());
    }
}
