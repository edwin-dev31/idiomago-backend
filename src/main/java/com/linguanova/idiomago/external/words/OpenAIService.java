package com.linguanova.idiomago.external.words;

import com.linguanova.idiomago.presentation.dto.translator.RefineTranslationResponseDTO;
import com.linguanova.idiomago.presentation.dto.translator.RefinedIdiomDTO;
import com.linguanova.idiomago.presentation.dto.translator.TranslateResponseDTO;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.linguanova.idiomago.util.AppRoutes.OPENAI_BASE_URL;

@Service
public class OpenAIService {

    private static final Logger log = LoggerFactory.getLogger(OpenAIService.class);
    private static final String DEFAULT_BASE_MODEL = "gpt-4.1-nano";
    private static final String DEFAULT_REFINE_MODEL = "gpt-4.1-mini";

    private final String apiKey;
    private final String baseModel;
    private final String refineModel;
    private final RestTemplate restTemplate;

    @Autowired
    public OpenAIService(
            @Value("${openai.api.key}") String apiKey,
            @Value("${openai.base.model:gpt-4.1-nano}") String baseModel,
            @Value("${openai.refine.model:gpt-4.1-mini}") String refineModel,
            RestTemplate restTemplate) {
        this.apiKey = apiKey;
        this.baseModel = baseModel;
        this.refineModel = refineModel;
        this.restTemplate = restTemplate;
    }

    public OpenAIService(String apiKey, String refineModel, RestTemplate restTemplate) {
        this(apiKey, DEFAULT_BASE_MODEL, refineModel, restTemplate);
    }

    public OpenAIService(String apiKey, RestTemplate restTemplate) {
        this(apiKey, DEFAULT_BASE_MODEL, DEFAULT_REFINE_MODEL, restTemplate);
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
            JSONObject message = new JSONObject()
                    .put("role", "user")
                    .put("content", prompt);

            JSONObject requestBody = new JSONObject()
                    .put("model", baseModel)
                    .put("messages", new JSONArray().put(message))
                    .put("response_format", new JSONObject().put("type", "json_object"))
                    .put("temperature", 0.5);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<String> request = new HttpEntity<>(requestBody.toString(), headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    OPENAI_BASE_URL, HttpMethod.POST, request, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JSONObject json = new JSONObject(response.getBody());
                String content = json
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");

                JSONObject parsed = new JSONObject(content);
                return new IAResponse(
                        parsed.optString("translation", word),
                        parsed.optString("example", ""),
                        parsed.optString("description", "")
                );
            }

            throw new IllegalStateException("OpenAI API returned unexpected status: " + response.getStatusCode());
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
            JSONArray messages = new JSONArray()
                    .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(new JSONObject().put("role", "user").put("content", userPrompt));

            JSONObject requestBody = new JSONObject()
                    .put("model", baseModel)
                    .put("messages", messages)
                    .put("response_format", new JSONObject().put("type", "json_object"))
                    .put("temperature", 0.2);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<String> request = new HttpEntity<>(requestBody.toString(), headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    OPENAI_BASE_URL, HttpMethod.POST, request, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JSONObject json = new JSONObject(response.getBody());
                String content = json
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");

                JSONObject parsed = new JSONObject(content);
                String translated = parsed.optString("translatedText", "").trim();
                if (translated.isEmpty()) {
                    translated = cleanText;
                }
                String detected = parsed.optString("detectedSourceLang", "").trim().toLowerCase();
                if (detected.isEmpty() || detected.equals("auto") || detected.equals("und")) {
                    detected = normalizedSource.equals("auto")
                            ? (normalizedTarget.equals("en") ? "es" : "en")
                            : normalizedSource;
                } else if (detected.contains("-")) {
                    detected = detected.split("-")[0];
                }

                return new TranslateResponseDTO(translated, detected);
            }

            throw new IllegalStateException("OpenAI API returned unexpected status: " + response.getStatusCode());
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
            JSONArray messages = new JSONArray()
                    .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(new JSONObject().put("role", "user").put("content", userPrompt.toString()));

            JSONObject requestBody = new JSONObject()
                    .put("model", refineModel)
                    .put("messages", messages)
                    .put("response_format", new JSONObject().put("type", "json_object"))
                    .put("temperature", 0.2);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<String> request = new HttpEntity<>(requestBody.toString(), headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    OPENAI_BASE_URL, HttpMethod.POST, request, String.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JSONObject json = new JSONObject(response.getBody());
                String content = json
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");

                JSONObject parsed = new JSONObject(content);
                String refined = parsed.optString("refinedTranslation", "").trim();
                if (refined.isEmpty()) {
                    refined = (draftTranslation != null && !draftTranslation.isBlank()) ? draftTranslation : text;
                }

                List<RefinedIdiomDTO> idioms = new ArrayList<>();
                JSONArray idiomsArr = parsed.optJSONArray("idioms");
                if (idiomsArr != null) {
                    for (int i = 0; i < idiomsArr.length(); i++) {
                        JSONObject item = idiomsArr.optJSONObject(i);
                        if (item == null) continue;
                        String expr = item.optString("expression", "").trim();
                        String meaning = item.optString("meaning", "").trim();
                        if (!expr.isEmpty() && !meaning.isEmpty()) {
                            idioms.add(new RefinedIdiomDTO(expr, meaning));
                        }
                    }
                }

                String nuanceNote = parsed.optString("nuanceNote", "").trim();
                return new RefineTranslationResponseDTO(refined, idioms, nuanceNote);
            }

            throw new IllegalStateException("OpenAI API returned unexpected status: " + response.getStatusCode());
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error refining contextual translation ({} -> {}): {}", sourceLang, targetLang, e.getMessage());
            throw new IllegalStateException("Failed to refine contextual translation. Please try again later.", e);
        }
    }
}
