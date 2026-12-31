package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.words.OpenAIService;
import com.linguanova.idiomago.presentation.dto.translator.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TranslatorControllerTest {

    @Mock
    private OpenAIService openAIService;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private TranslatorController controller;

    @BeforeEach
    void setUp() {
        controller = new TranslatorController(openAIService, authenticatedUserService);
    }

    @Test
    void translateBase_checksAuthAndDelegatesToOpenAIService() {
        TranslateRequestDTO req = new TranslateRequestDTO("Hello world", "auto", "es");
        TranslateResponseDTO expected = new TranslateResponseDTO("Hola mundo", "en");

        when(authenticatedUserService.getCurrentUserId()).thenReturn(1L);
        when(openAIService.translateBase("Hello world", "auto", "es")).thenReturn(expected);

        ResponseEntity<TranslateResponseDTO> res = controller.translateBase(req);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(expected, res.getBody());
        verify(authenticatedUserService).getCurrentUserId();
    }

    @Test
    void refineTranslation_checksAuthAndDelegatesToOpenAIService() {
        RefineTranslationRequestDTO req = new RefineTranslationRequestDTO(
                "Break a leg", "en", "es", "Rómpete una pierna");
        RefineTranslationResponseDTO expected = new RefineTranslationResponseDTO(
                "¡Mucha suerte!",
                List.of(new RefinedIdiomDTO("break a leg", "buena suerte")),
                "Expresión idiomática de teatro."
        );

        when(authenticatedUserService.getCurrentUserId()).thenReturn(1L);
        when(openAIService.refineContextualTranslation("Break a leg", "en", "es", "Rómpete una pierna"))
                .thenReturn(expected);

        ResponseEntity<RefineTranslationResponseDTO> res = controller.refineTranslation(req);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(expected, res.getBody());
        verify(authenticatedUserService).getCurrentUserId();
    }
}
