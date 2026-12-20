package com.linguanova.idiomago.external.words;

import com.linguanova.idiomago.presentation.dto.translator.RefineTranslationResponseDTO;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpenAIServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private OpenAIService openAIService;

    @BeforeEach
    void setUp() {
        openAIService = new OpenAIService("test-api-key", "gpt-4.1-mini", restTemplate);
    }

    @Test
    void refineContextualTranslation_returnsNaturalTranslationAndContextualIdioms() throws Exception {
        JSONObject modelPayload = new JSONObject()
                .put("refinedTranslation", "Se le escapó el secreto de la fiesta sin querer.")
                .put("idioms", new JSONArray().put(
                        new JSONObject()
                                .put("expression", "let the cat out of the bag")
                                .put("meaning", "revelar un secreto sin querer")))
                .put("nuanceNote", "Se usa en sentido figurado para hablar de un secreto.");

        JSONObject openAiResponse = new JSONObject()
                .put("choices", new JSONArray().put(
                        new JSONObject().put("message", new JSONObject().put("content", modelPayload.toString()))));

        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(openAiResponse.toString(), HttpStatus.OK));

        RefineTranslationResponseDTO result = openAIService.refineContextualTranslation(
                "He accidentally let the cat out of the bag about the party.",
                "en",
                "es",
                "Accidentalmente dejó que el gato saliera de la bolsa sobre la fiesta."
        );

        assertEquals("Se le escapó el secreto de la fiesta sin querer.", result.refinedTranslation());
        assertEquals(1, result.idioms().size());
        assertEquals("let the cat out of the bag", result.idioms().get(0).expression());
        assertEquals("revelar un secreto sin querer", result.idioms().get(0).meaning());
        assertFalse(result.nuanceNote().isEmpty());
    }

    @Test
    void refineContextualTranslation_keepsLiteralContextWithNoFalseIdioms() throws Exception {
        JSONObject modelPayload = new JSONObject()
                .put("refinedTranslation", "La veterinaria sacó al gato de la bolsa.")
                .put("idioms", new JSONArray())
                .put("nuanceNote", "");

        JSONObject openAiResponse = new JSONObject()
                .put("choices", new JSONArray().put(
                        new JSONObject().put("message", new JSONObject().put("content", modelPayload.toString()))));

        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(openAiResponse.toString(), HttpStatus.OK));

        RefineTranslationResponseDTO result = openAIService.refineContextualTranslation(
                "The vet let the cat out of the bag.",
                "en",
                "es",
                "La veterinaria dejó que el gato saliera de la bolsa."
        );

        assertEquals("La veterinaria sacó al gato de la bolsa.", result.refinedTranslation());
        assertTrue(result.idioms().isEmpty());
        assertEquals("", result.nuanceNote());
    }

    @Test
    void refineContextualTranslation_throwsCleanExceptionOnProviderFailure() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RuntimeException("Upstream timeout"));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> openAIService.refineContextualTranslation("Hello", "en", "es", "Hola")
        );

        assertTrue(ex.getMessage().contains("Failed to refine contextual translation"));
    }
}
