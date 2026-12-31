package com.linguanova.idiomago.presentation.controller.engagement;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.reaction.ReactionDTO;
import com.linguanova.idiomago.service.impl.engagement.ReactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReactionControllerTest {

    @Mock
    private ReactionService service;

    @Mock
    private AuthenticatedUserService authenticatedUserService;

    @InjectMocks
    private ReactionController controller;

    @Test
    void getByWordTranslation_returnsOkEmptyListWhenNoReactions() {
        when(service.getByWordTranslationId(7L)).thenReturn(List.of());

        ResponseEntity<List<ReactionDTO>> response = controller.getByWordTranslation(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
    }

    @Test
    void getByWordTranslation_returnsReactionsWhenPresent() {
        ReactionDTO dto = new ReactionDTO();
        when(service.getByWordTranslationId(7L)).thenReturn(List.of(dto));

        ResponseEntity<List<ReactionDTO>> response = controller.getByWordTranslation(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
    }
}
