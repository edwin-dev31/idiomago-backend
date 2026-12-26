package com.linguanova.idiomago.external.words;

import com.linguanova.idiomago.presentation.dto.interview.EvaluateInterviewAnswerRequestDTO;
import com.linguanova.idiomago.presentation.dto.interview.EvaluateInterviewAnswerResponseDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayRequestDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayResponseDTO;
import com.linguanova.idiomago.presentation.dto.translator.RefineTranslationResponseDTO;
import com.linguanova.idiomago.presentation.dto.translator.TranslateResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OpenAIServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ChatClient chatClient;

    private OpenAIService openAIService;

    @BeforeEach
    void setUp() {
        openAIService = new OpenAIService(chatClient, JsonMapper.builder().build(), "gpt-4.1-nano", "gpt-4.1-mini");
    }

    @Test
    void refineContextualTranslation_returnsNaturalTranslationAndContextualIdioms() {
        String payload = """
                {
                  "refinedTranslation": "Se le escapó el secreto de la fiesta sin querer.",
                  "idioms": [
                    { "expression": "let the cat out of the bag", "meaning": "revelar un secreto sin querer" }
                  ],
                  "nuanceNote": "Se usa en sentido figurado para hablar de un secreto."
                }
                """;

        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenReturn(payload);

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
    void refineContextualTranslation_keepsLiteralContextWithNoFalseIdioms() {
        String payload = """
                {
                  "refinedTranslation": "La veterinaria sacó al gato de la bolsa.",
                  "idioms": [],
                  "nuanceNote": ""
                }
                """;

        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenReturn(payload);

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
        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenThrow(new RuntimeException("Upstream timeout"));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> openAIService.refineContextualTranslation("Hello", "en", "es", "Hola")
        );

        assertTrue(ex.getMessage().contains("Failed to refine contextual translation"));
    }

    @Test
    void translateBase_translatesAndDetectsLanguage() {
        String payload = """
                {
                  "translatedText": "Es pan comido.",
                  "detectedSourceLang": "en-US"
                }
                """;

        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenReturn(payload);

        TranslateResponseDTO result = openAIService.translateBase("It's a piece of cake.", "auto", "es");

        assertEquals("Es pan comido.", result.translatedText());
        assertEquals("en", result.detectedSourceLang());
    }

    @Test
    void translateBase_shortCircuitsWhenSameLanguageOrBlank() {
        TranslateResponseDTO same = openAIService.translateBase("Hola mundo", "es", "es");
        TranslateResponseDTO blank = openAIService.translateBase("   ", "auto", "es");

        assertEquals("Hola mundo", same.translatedText());
        assertEquals("es", same.detectedSourceLang());
        assertEquals("", blank.translatedText());
        assertEquals("es", blank.detectedSourceLang());
        verifyNoInteractions(chatClient);
    }

    @Test
    void translateBase_throwsCleanExceptionOnProviderFailure() {
        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenThrow(new RuntimeException("Connection error"));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> openAIService.translateBase("Hello", "en", "es")
        );

        assertTrue(ex.getMessage().contains("Failed to translate text"));
    }

    @Test
    void getWordExplanation_parsesStructuredResponse() {
        String payload = """
                {
                  "translation": "perro",
                  "example": "The dog is friendly.",
                  "description": "A domesticated canine."
                }
                """;

        when(chatClient.prompt().user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenReturn(payload);

        IAResponse result = openAIService.getWordExplanation("dog", "es");

        assertEquals("perro", result.getWord());
        assertEquals("The dog is friendly.", result.getExample());
        assertEquals("A domesticated canine.", result.getDescription());
    }

    @Test
    void generateRoleplayReply_parsesStructuredRoleplayResponse() {
        String payload = """
                {
                  "reply": "Welcome! Do you have your boarding pass ready?",
                  "translation": "¡Bienvenido! ¿Tiene su pase de abordar listo?",
                  "feedback": "Muy natural tu saludo.",
                  "usedExpressions": ["check in"],
                  "suggestedReplies": ["Yes, here it is on my phone.", "Let me pull it up quickly."]
                }
                """;

        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenReturn(payload);

        RoleplayRequestDTO req = new RoleplayRequestDTO(
                "Airport check-in",
                "Flying to Madrid with one carry-on bag",
                "en",
                "es",
                "B1",
                "Hi, I need to check in for my flight to Madrid.",
                java.util.List.of(),
                java.util.List.of("check in")
        );

        RoleplayResponseDTO result = openAIService.generateRoleplayReply(req);

        assertEquals("Welcome! Do you have your boarding pass ready?", result.reply());
        assertEquals(1, result.usedExpressions().size());
        assertEquals("check in", result.usedExpressions().get(0));
        assertEquals(2, result.suggestedReplies().size());
    }

    @Test
    void evaluateInterviewAnswer_parsesScoreFeedbackAndVocab() {
        String payload = """
                {
                  "score": 88,
                  "verdict": "¡Muy buena respuesta!",
                  "improvedAnswer": "Last year I led the planning and evaluated several technologies.",
                  "feedback": "Clara y directa; 'evaluated' suena más natural que 'validated'.",
                  "keyVocab": [
                    { "expression": "evaluate technologies", "meaningEs": "evaluar tecnologías" }
                  ]
                }
                """;

        when(chatClient.prompt().system(anyString()).user(anyString()).options(any(ChatOptions.Builder.class)).call().content())
                .thenReturn(payload);

        EvaluateInterviewAnswerRequestDTO req = new EvaluateInterviewAnswerRequestDTO(
                "El año pasado trabajé en un proyecto...",
                "Last year I worked on a project to plan and validate technologies.",
                "Last year I was responsible for planning and evaluating technologies.",
                "FULLSTACK",
                "en",
                "es"
        );

        EvaluateInterviewAnswerResponseDTO result = openAIService.evaluateInterviewAnswer(req);

        assertEquals(88, result.score());
        assertEquals("¡Muy buena respuesta!", result.verdict());
        assertEquals(1, result.keyVocab().size());
        assertEquals("evaluate technologies", result.keyVocab().get(0).expression());
    }
}
