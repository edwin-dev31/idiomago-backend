package com.linguanova.idiomago.external.words;

import com.linguanova.idiomago.presentation.dto.interview.EvaluateInterviewAnswerRequestDTO;
import com.linguanova.idiomago.presentation.dto.interview.EvaluateInterviewAnswerResponseDTO;
import com.linguanova.idiomago.presentation.dto.interview.InterviewVocabDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayRequestDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayResponseDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayTurnDTO;
import com.linguanova.idiomago.presentation.dto.translator.RefineTranslationResponseDTO;
import com.linguanova.idiomago.presentation.dto.translator.RefinedIdiomDTO;
import com.linguanova.idiomago.presentation.dto.translator.TranslateResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

@Service
public class OpenAIService {

    private static final Logger log = LoggerFactory.getLogger(OpenAIService.class);
    private static final String DEFAULT_BASE_MODEL = "gpt-6-luna";
    private static final String DEFAULT_REFINE_MODEL = "gpt-5.4-mini";

    private final ChatClient chatClient;
    private final JsonMapper jsonMapper;
    private final String baseModel;
    private final String refineModel;

    @Autowired
    public OpenAIService(
            ChatClient.Builder chatClientBuilder,
            JsonMapper jsonMapper,
            @Value("${openai.base.model:gpt-6-luna}") String baseModel,
            @Value("${openai.refine.model:gpt-5.4-mini}") String refineModel) {
        this.chatClient = chatClientBuilder.build();
        this.jsonMapper = jsonMapper;
        this.baseModel = baseModel;
        this.refineModel = refineModel;
    }

    OpenAIService(ChatClient chatClient, JsonMapper jsonMapper, String baseModel, String refineModel) {
        this.chatClient = chatClient;
        this.jsonMapper = jsonMapper;
        this.baseModel = baseModel;
        this.refineModel = refineModel;
    }

    OpenAIService(ChatClient chatClient, JsonMapper jsonMapper) {
        this(chatClient, jsonMapper, DEFAULT_BASE_MODEL, DEFAULT_REFINE_MODEL);
    }

    public IAResponse getWordExplanation(String word, String language) {
        String prompt = String.format("""
                Given the following:
                - Word: "%s"
                - Target language: "%s"
                Return ONLY a valid JSON object with these exact fields:
                {
                  "translation": "...",
                  "example": "...",
                  "description": "..."
                }
                Be brief, clear, and focused on learning that word.
                """, word, language);

        try {
            var options = OpenAiChatOptions.builder()
                    .model(baseModel)
                    .responseFormat(OpenAiChatModel.ResponseFormat.builder()
                            .type(OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
                            .build());

            String content = chatClient.prompt()
                    .user(prompt)
                    .options(options)
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                throw new IllegalStateException("OpenAI returned empty content");
            }

            JsonNode parsed = jsonMapper.readTree(content);
            return new IAResponse(
                    textOrDefault(parsed, "translation", word),
                    textOrDefault(parsed, "example", ""),
                    textOrDefault(parsed, "description", "")
            );
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error calling OpenAI for word '{}' ({}): {}", word, language, e.getMessage());
            throw new IllegalStateException("Failed to generate AI translation. Please try again later.", e);
        }
    }

    public TranslateResponseDTO translateBase(String text, String sourceLang, String targetLang) {
        String cleanText = text == null ? "" : text.trim();
        String normalizedSource = (sourceLang == null || sourceLang.isBlank()) ? "auto" : sourceLang.trim().toLowerCase();
        String normalizedTarget = targetLang.trim().toLowerCase();

        if (cleanText.isEmpty()) {
            return new TranslateResponseDTO("", normalizedSource.equals("auto") ? normalizedTarget : normalizedSource);
        }

        if (!normalizedSource.equals("auto") && normalizedSource.equals(normalizedTarget)) {
            return new TranslateResponseDTO(cleanText, normalizedSource);
        }

        String systemPrompt = """
                You are a fast, accurate translator.
                Translate the user's text naturally into the target language, preserving tone and meaning (including common idioms and phrasal verbs in context).
                If source language is "auto", detect it and return its 2-letter ISO-639-1 code (e.g. "en", "es", "fr").
                Return ONLY a valid JSON object with these exact keys:
                {
                  "translatedText": "...",
                  "detectedSourceLang": "en"
                }
                """;

        String userPrompt = "Source language: " + normalizedSource + "\n"
                + "Target language: " + normalizedTarget + "\n"
                + "Text:\n\"\"\"\n" + cleanText + "\n\"\"\"";

        try {
            var options = OpenAiChatOptions.builder()
                    .model(baseModel)
                    .responseFormat(OpenAiChatModel.ResponseFormat.builder()
                            .type(OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
                            .build());

            String content = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .options(options)
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                throw new IllegalStateException("OpenAI returned empty content");
            }

            JsonNode parsed = jsonMapper.readTree(content);
            String translated = textOrDefault(parsed, "translatedText", "").trim();
            if (translated.isEmpty()) {
                translated = cleanText;
            }
            String detected = textOrDefault(parsed, "detectedSourceLang", "").trim().toLowerCase();
            if (detected.isEmpty() || detected.equals("auto") || detected.equals("und")) {
                detected = normalizedSource.equals("auto")
                        ? (normalizedTarget.equals("en") ? "es" : "en")
                        : normalizedSource;
            } else if (detected.contains("-")) {
                detected = detected.split("-")[0];
            }

            return new TranslateResponseDTO(translated, detected);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error translating text ({} -> {}): {}", normalizedSource, normalizedTarget, e.getMessage());
            throw new IllegalStateException("Failed to translate text. Please try again later.", e);
        }
    }

    public RefineTranslationResponseDTO refineContextualTranslation(
            String text,
            String sourceLang,
            String targetLang,
            String draftTranslation) {

        String systemPrompt = """
                You are an expert bilingual translator and linguist.
                Your job is to produce a 100% natural, context-accurate translation in the target language—exactly how a native speaker would say it.
                Rules:
                1. Preserve exact meaning, verb tense, grammatical person, tone, and register.
                2. Carefully disambiguate literal vs. idiomatic expressions using the full sentence context:
                   - If an idiom or phrasal verb is used figuratively, translate it idiomatically and conjugate it naturally inside the sentence.
                   - If an expression is used literally (e.g., a vet literally taking a cat out of a bag), translate it literally and DO NOT list it as an idiom.
                3. In "idioms", ONLY include expressions or phrasal verbs that are genuinely used figuratively/idiomatically in THIS specific sentence. If none apply, return an empty array [].
                4. Keep "nuanceNote" to at most one brief sentence in the target language explaining a useful nuance/idiom choice, or "" if the translation is straightforward.
                5. Return ONLY a valid JSON object with these exact keys:
                {
                  "refinedTranslation": "...",
                  "idioms": [
                    { "expression": "...", "meaning": "..." }
                  ],
                  "nuanceNote": "..."
                }
                """;

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Source language: ").append(sourceLang).append("\n");
        userPrompt.append("Target language: ").append(targetLang).append("\n");
        userPrompt.append("Original text:\n\"\"\"\n").append(text.trim()).append("\n\"\"\"\n");
        if (draftTranslation != null && !draftTranslation.isBlank()) {
            userPrompt.append("Machine draft (may be too literal or miss idioms):\n\"\"\"\n")
                    .append(draftTranslation.trim())
                    .append("\n\"\"\"\n");
        }

        try {
            var options = OpenAiChatOptions.builder()
                    .model(refineModel)
                    .responseFormat(OpenAiChatModel.ResponseFormat.builder()
                            .type(OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
                            .build());

            String content = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt.toString())
                    .options(options)
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                throw new IllegalStateException("OpenAI returned empty content");
            }

            JsonNode parsed = jsonMapper.readTree(content);
            String refined = textOrDefault(parsed, "refinedTranslation", "").trim();
            if (refined.isEmpty()) {
                refined = (draftTranslation != null && !draftTranslation.isBlank()) ? draftTranslation : text;
            }

            List<RefinedIdiomDTO> idioms = new ArrayList<>();
            JsonNode idiomsNode = parsed.path("idioms");
            if (idiomsNode.isArray()) {
                for (JsonNode item : idiomsNode) {
                    String expr = textOrDefault(item, "expression", "").trim();
                    String meaning = textOrDefault(item, "meaning", "").trim();
                    if (!expr.isEmpty() && !meaning.isEmpty()) {
                        idioms.add(new RefinedIdiomDTO(expr, meaning));
                    }
                }
            }

            String nuanceNote = textOrDefault(parsed, "nuanceNote", "").trim();
            return new RefineTranslationResponseDTO(refined, idioms, nuanceNote);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error refining contextual translation ({} -> {}): {}", sourceLang, targetLang, e.getMessage());
            throw new IllegalStateException("Failed to refine contextual translation. Please try again later.", e);
        }
    }

    public RoleplayResponseDTO generateRoleplayReply(RoleplayRequestDTO request) {
        String targetLang = (request.targetLanguage() == null || request.targetLanguage().isBlank())
                ? "en" : request.targetLanguage().trim();
        String nativeLang = (request.nativeLanguage() == null || request.nativeLanguage().isBlank())
                ? "es" : request.nativeLanguage().trim();
        String level = (request.level() == null || request.level().isBlank())
                ? "B1" : request.level().trim().toUpperCase();

        String systemPrompt = """
                You are a warm, realistic conversation partner for language roleplay practice.
                Stay in character for the requested scenario and reply naturally in the target language (%s) appropriate for CEFR level %s.
                Rules:
                1. Keep "reply" concise (1-3 natural sentences) and always end with a natural follow-up question or cue so the learner can keep talking.
                2. Provide "translation": a natural translation of your reply into the learner's native language (%s).
                3. Provide "feedback": one brief, encouraging coaching tip in %s if the learner made a grammar/naturalness slip or could sound more idiomatic; otherwise give a short positive note (max 1-2 sentences).
                4. If target expressions were provided, detect any that the learner used (exact or conjugated form) in "usedExpressions", and try to naturally weave one into the conversation when helpful.
                5. Provide "suggestedReplies": exactly 2 short, natural reply ideas in %s that the learner could say next.
                6. Return ONLY a valid JSON object with these exact keys:
                {
                  "reply": "...",
                  "translation": "...",
                  "feedback": "...",
                  "usedExpressions": ["..."],
                  "suggestedReplies": ["...", "..."]
                }
                """.formatted(targetLang, level, nativeLang, nativeLang, targetLang);

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Scenario: ").append(request.scenario().trim()).append("\n");
        if (request.customContext() != null && !request.customContext().isBlank()) {
            userPrompt.append("Additional user-provided context (adapt the roleplay closely to this): ")
                    .append(request.customContext().trim())
                    .append("\n");
        }
        if (request.targetExpressions() != null && !request.targetExpressions().isEmpty()) {
            userPrompt.append("Learner target expressions to practice: ")
                    .append(String.join(", ", request.targetExpressions()))
                    .append("\n");
        }
        if (request.history() != null && !request.history().isEmpty()) {
            userPrompt.append("\nConversation so far:\n");
            for (RoleplayTurnDTO turn : request.history()) {
                userPrompt.append(turn.role()).append(": ").append(turn.content()).append("\n");
            }
        }
        userPrompt.append("\nLatest learner message:\n").append(request.userMessage().trim());

        try {
            var options = OpenAiChatOptions.builder()
                    .model(baseModel)
                    .responseFormat(OpenAiChatModel.ResponseFormat.builder()
                            .type(OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
                            .build());

            String content = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt.toString())
                    .options(options)
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                throw new IllegalStateException("OpenAI returned empty content");
            }

            JsonNode parsed = jsonMapper.readTree(content);
            String reply = textOrDefault(parsed, "reply", "").trim();
            if (reply.isEmpty()) {
                throw new IllegalStateException("OpenAI returned empty roleplay reply");
            }
            String translation = textOrDefault(parsed, "translation", "").trim();
            String feedback = textOrDefault(parsed, "feedback", "").trim();

            List<String> usedExpressions = stringList(parsed.path("usedExpressions"));
            List<String> suggestedReplies = stringList(parsed.path("suggestedReplies"));
            if (suggestedReplies.size() > 3) {
                suggestedReplies = suggestedReplies.subList(0, 3);
            }

            return new RoleplayResponseDTO(reply, translation, feedback, usedExpressions, suggestedReplies);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error generating roleplay reply for scenario '{}': {}", request.scenario(), e.getMessage());
            throw new IllegalStateException("Failed to generate roleplay response. Please try again later.", e);
        }
    }

    public EvaluateInterviewAnswerResponseDTO evaluateInterviewAnswer(EvaluateInterviewAnswerRequestDTO request) {
        String targetLang = (request.targetLanguage() == null || request.targetLanguage().isBlank())
                ? "en" : request.targetLanguage().trim();
        String nativeLang = (request.nativeLanguage() == null || request.nativeLanguage().isBlank())
                ? "es" : request.nativeLanguage().trim();
        String role = (request.roleFocus() == null || request.roleFocus().isBlank())
                ? "SOFTWARE_DEV" : request.roleFocus().trim();

        String systemPrompt = """
                You are an encouraging, expert technical interview communication coach.
                The learner is practicing how to express a real job-interview idea in %s (role focus: %s).
                Evaluate their response for clarity, grammar, and natural interview phrasing.
                Rules:
                1. "score": integer 0-100 reflecting meaning accuracy + naturalness (be fair and encouraging; minor slips still score 75-90).
                2. "verdict": short 3-6 word headline in %s (e.g., "¡Muy buena respuesta!", "Clara, pero puede sonar más natural").
                3. "improvedAnswer": a polished, natural version in %s that a strong candidate would say in a real interview (1-3 sentences).
                4. "feedback": 1-2 concise sentences in %s explaining what worked well and one concrete improvement.
                5. "keyVocab": 2-4 useful expressions or technical-interview phrases from "improvedAnswer" with their natural meaning in %s.
                6. Return ONLY a valid JSON object with these exact keys:
                {
                  "score": 85,
                  "verdict": "...",
                  "improvedAnswer": "...",
                  "feedback": "...",
                  "keyVocab": [
                    { "expression": "...", "meaningEs": "..." }
                  ]
                }
                """.formatted(targetLang, role, nativeLang, targetLang, nativeLang, nativeLang);

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Task / Idea to express: ").append(request.promptEs().trim()).append("\n");
        if (request.sampleAnswer() != null && !request.sampleAnswer().isBlank()) {
            userPrompt.append("Reference model answer: ").append(request.sampleAnswer().trim()).append("\n");
        }
        userPrompt.append("Learner's answer:\n\"\"\"\n").append(request.userAnswer().trim()).append("\n\"\"\"");

        try {
            var options = OpenAiChatOptions.builder()
                    .model(baseModel)
                    .responseFormat(OpenAiChatModel.ResponseFormat.builder()
                            .type(OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
                            .build());

            String content = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt.toString())
                    .options(options)
                    .call()
                    .content();

            if (content == null || content.isBlank()) {
                throw new IllegalStateException("OpenAI returned empty content");
            }

            JsonNode parsed = jsonMapper.readTree(content);
            int score = parsed.path("score").isNumber() ? parsed.path("score").asInt() : 75;
            score = Math.max(0, Math.min(100, score));

            String verdict = textOrDefault(parsed, "verdict", "¡Buen intento!").trim();
            String improvedAnswer = textOrDefault(parsed, "improvedAnswer",
                    request.sampleAnswer() != null ? request.sampleAnswer() : request.userAnswer()).trim();
            String feedback = textOrDefault(parsed, "feedback", "").trim();

            List<InterviewVocabDTO> vocab = new ArrayList<>();
            JsonNode vocabNode = parsed.path("keyVocab");
            if (vocabNode.isArray()) {
                for (JsonNode item : vocabNode) {
                    String expr = textOrDefault(item, "expression", "").trim();
                    String meaning = textOrDefault(item, "meaningEs", "").trim();
                    if (!expr.isEmpty() && !meaning.isEmpty()) {
                        vocab.add(new InterviewVocabDTO(expr, meaning));
                    }
                }
            }

            return new EvaluateInterviewAnswerResponseDTO(score, verdict, improvedAnswer, feedback, vocab);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error evaluating interview answer: {}", e.getMessage());
            throw new IllegalStateException("Failed to evaluate interview answer. Please try again later.", e);
        }
    }

    private static List<String> stringList(JsonNode node) {
        List<String> result = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                if (item.isString()) {
                    String val = item.asString().trim();
                    if (!val.isEmpty()) {
                        result.add(val);
                    }
                }
            }
        }
        return result;
    }

    private static String textOrDefault(JsonNode node, String field, String fallback) {
        JsonNode child = node.path(field);
        return child.isString() ? child.asString() : fallback;
    }
}
