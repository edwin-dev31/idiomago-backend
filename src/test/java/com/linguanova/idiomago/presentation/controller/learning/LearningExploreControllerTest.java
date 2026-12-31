package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.presentation.dto.explore.*;
import com.linguanova.idiomago.service.impl.learning.LearningExploreService;
import com.linguanova.idiomago.util.enums.ExpressionRegister;
import com.linguanova.idiomago.util.enums.ExpressionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningExploreControllerTest {

    @Mock
    private LearningExploreService exploreService;

    @InjectMocks
    private LearningExploreController controller;

    @Test
    void listSituations_returnsOk() {
        LearningSituationDTO dto = new LearningSituationDTO(1L, "travel", "Viajes", "Vuelos", "plane", 2, 10, 4, 3, 2, 1);
        when(exploreService.listSituations()).thenReturn(List.of(dto));

        ResponseEntity<List<LearningSituationDTO>> response = controller.listSituations();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    void searchExpressions_returnsPage() {
        LearningExpressionDTO dto = new LearningExpressionDTO(
                1L, 1L, "travel", "Viajes", ExpressionType.PHRASAL_VERB, "en",
                "check in", "check", "registrarse", "revisar adentro", ExpressionRegister.NEUTRAL,
                "Check in online.", "Regístrate en línea.", null, null
        );
        when(exploreService.searchExpressions("travel", ExpressionType.PHRASAL_VERB, null, null, null, 0, 24))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<Page<LearningExpressionDTO>> response =
                controller.searchExpressions("travel", ExpressionType.PHRASAL_VERB, null, null, null, 0, 24);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().getTotalElements());
    }

    @Test
    void createAndPatchExpression_returnCreatedAndOk() {
        CreateLearningExpressionDTO createDto = new CreateLearningExpressionDTO(
                "work", ExpressionType.IDIOM, "en", "call it a day", null,
                "terminar por hoy", null, ExpressionRegister.CASUAL,
                "Let's call it a day.", "Terminemos por hoy.", null, null
        );
        LearningExpressionDTO saved = new LearningExpressionDTO(
                5L, 4L, "work", "Trabajo", ExpressionType.IDIOM, "en",
                "call it a day", null, "terminar por hoy", null, ExpressionRegister.CASUAL,
                "Let's call it a day.", "Terminemos por hoy.", null, null
        );
        when(exploreService.createExpression(createDto)).thenReturn(saved);

        ResponseEntity<LearningExpressionDTO> created = controller.createExpression(createDto);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(5L, created.getBody().id());

        PatchLearningExpressionDTO patchDto = new PatchLearningExpressionDTO(
                null, null, null, null, null, "dar por terminada la jornada", null, null, null, null, null, null
        );
        LearningExpressionDTO patched = new LearningExpressionDTO(
                5L, 4L, "work", "Trabajo", ExpressionType.IDIOM, "en",
                "call it a day", null, "dar por terminada la jornada", null, ExpressionRegister.CASUAL,
                "Let's call it a day.", "Terminemos por hoy.", null, null
        );
        when(exploreService.patchExpression(5L, patchDto)).thenReturn(patched);

        ResponseEntity<LearningExpressionDTO> updated = controller.patchExpression(5L, patchDto);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals("dar por terminada la jornada", updated.getBody().meaningEs());
    }
}
