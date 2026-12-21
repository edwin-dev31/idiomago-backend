package com.linguanova.idiomago.external.images;

import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Random;

import static com.linguanova.idiomago.util.AppRoutes.IMAGES_BASE_URL;

@Service
public class UnsplashService {

    private static final Logger log = LoggerFactory.getLogger(UnsplashService.class);
    private static final Random RANDOM = new Random(); // NOSONAR S5547: Used only to select a random image

    private final String accessKey;
    private final RestTemplate restTemplate;

    public UnsplashService(@Value("${unsplash.access.key}") String accessKey, RestTemplate restTemplate) {
        this.accessKey = accessKey;
        this.restTemplate = restTemplate;
    }

    public String getImageUrlForWord(String word) {
        int perPage = RANDOM.nextInt(30) + 1;

        try {
            URI uri = buildSearchUri(word, perPage);
            ResponseEntity<String> response = restTemplate.getForEntity(uri, String.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                String imageUrl = extractRandomImageUrl(response.getBody());
                if (imageUrl != null) {
                    return imageUrl;
                }
            }

            URI fallbackUri = buildSearchUri(word, 1);
            response = restTemplate.getForEntity(fallbackUri, String.class);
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
            JSONObject json = new JSONObject(jsonBody);
            if (!json.has("results")) {
                return null;
            }

            JSONArray results = json.getJSONArray("results");
            if (results.length() == 0) {
                return null;
            }

            int index = RANDOM.nextInt(results.length());
            JSONObject image = results.getJSONObject(index);
            if (image.has("urls") && image.getJSONObject("urls").has("regular")) {
                return image.getJSONObject("urls").getString("regular");
            }
        } catch (Exception e) {
            log.warn("Error parsing Unsplash JSON response: {}", e.getMessage());
        }

        return null;
    }
}
