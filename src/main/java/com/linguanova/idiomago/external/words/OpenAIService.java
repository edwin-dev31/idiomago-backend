package com.linguanova.idiomago.external.words;

import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import static com.linguanova.idiomago.util.AppRoutes.OPENAI_BASE_URL;

@Service
public class OpenAIService {

    private static final Logger log = LoggerFactory.getLogger(OpenAIService.class);
    private static final String MODEL = "gpt-4.1-nano";

    private final String apiKey;
    private final RestTemplate restTemplate;

    public OpenAIService(@Value("${openai.api.key}") String apiKey, RestTemplate restTemplate) {
        this.apiKey = apiKey;
        this.restTemplate = restTemplate;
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
                    .put("model", MODEL)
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
}
