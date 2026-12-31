package com.linguanova.idiomago.external.images;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.Random;

import static com.linguanova.idiomago.util.constants.AppRoutes.IMAGES_BASE_URL;

@Service
public class UnsplashService {

    private static final Logger log = LoggerFactory.getLogger(UnsplashService.class);
    private static final Random RANDOM = new Random(); // NOSONAR S5547: Used only to select a random image

    private final String accessKey;
    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public UnsplashService(
            @Value("${unsplash.access.key}") String accessKey,
            RestClient restClient,
            JsonMapper jsonMapper) {
        this.accessKey = accessKey;
        this.restClient = restClient;
        this.jsonMapper = jsonMapper;
    }

    public String getImageUrlForWord(String word) {
        int perPage = RANDOM.nextInt(30) + 1;

        try {
            URI uri = buildSearchUri(word, perPage);
            ResponseEntity<String> response = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .toEntity(String.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                String imageUrl = extractRandomImageUrl(response.getBody());
                if (imageUrl != null) {
                    return imageUrl;
                }
            }

            URI fallbackUri = buildSearchUri(word, 1);
            response = restClient.get()
                    .uri(fallbackUri)
                    .retrieve()
                    .toEntity(String.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return extractRandomImageUrl(response.getBody());
            }
        } catch (Exception e) {
            log.warn("Error fetching image from Unsplash for '{}': {}", word, e.getMessage());
        }

        return null;
    }

    private URI buildSearchUri(String word, int perPage) {
        return UriComponentsBuilder.fromUriString(IMAGES_BASE_URL)
                .queryParam("query", word)
                .queryParam("client_id", accessKey)
                .queryParam("per_page", perPage)
                .build()
                .encode()
                .toUri();
    }

    private String extractRandomImageUrl(String jsonBody) {
        try {
            JsonNode root = jsonMapper.readTree(jsonBody);
            JsonNode results = root.path("results");
            if (!results.isArray() || results.isEmpty()) {
                return null;
            }

            int index = RANDOM.nextInt(results.size());
            JsonNode regular = results.get(index).path("urls").path("regular");
            if (regular.isString() && !regular.asString().isBlank()) {
                return regular.asString();
            }
        } catch (Exception e) {
            log.warn("Error parsing Unsplash JSON response: {}", e.getMessage());
        }

        return null;
    }
}
