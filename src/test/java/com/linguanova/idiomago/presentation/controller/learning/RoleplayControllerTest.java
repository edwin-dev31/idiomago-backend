package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.external.words.OpenAIService;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayRequestDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayResponseDTO;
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
class RoleplayControllerTest {

    @Mock
    private OpenAIService openAIService;

    @InjectMocks
    private RoleplayController controller;

    @Test
    void reply_returnsOkWithRoleplayResponse() {
        RoleplayRequestDTO request = new RoleplayRequestDTO(
                "Ordering at a restaurant",
                "Anniversary dinner, vegetarian menu",
                "en",
                "es",
                "B1",
                "Hi, could we get a table for two?",
                List.of(),
                List.of("eat out")
        );
        RoleplayResponseDTO expected = new RoleplayResponseDTO(
                "Of course! Right this way. Would you like to start with some water?",
                "¡Por supuesto! Por aquí. ¿Les gustaría empezar con agua?",
                "¡Excelente uso de 'could we get'!",
                List.of(),
                List.of("Yes, sparkling water please.", "Just tap water for now, thanks.")
        );

        when(openAIService.generateRoleplayReply(request)).thenReturn(expected);

        ResponseEntity<RoleplayResponseDTO> response = controller.reply(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(expected.reply(), response.getBody().reply());
        assertEquals(2, response.getBody().suggestedReplies().size());
    }
}
