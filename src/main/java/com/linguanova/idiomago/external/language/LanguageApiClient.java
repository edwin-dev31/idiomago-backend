package com.linguanova.idiomago.external.language;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static com.linguanova.idiomago.util.constants.AppRoutes.LANGUAGE_BASE_URL;

@Component
public class LanguageApiClient {

    private final RestClient restClient;

    public LanguageApiClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public List<Map<String, String>> fetchLanguagesFromExternalApi() {
        List<Map<String, Object>> response = restClient.get()
                .uri(LANGUAGE_BASE_URL)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        if (response == null) {
            return List.of();
        }

        return response.stream()
                .map(lang -> Map.of(
                        "code", lang.get("code").toString(),
                        "name", lang.get("name").toString()
                ))
                .toList();
    }
}
