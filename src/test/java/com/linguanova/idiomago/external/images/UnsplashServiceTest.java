package com.linguanova.idiomago.external.images;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UnsplashServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private UnsplashService unsplashService;

    @BeforeEach
    void setUp() {
        unsplashService = new UnsplashService("test-access-key", restTemplate);
    }

    @Test
    void getImageUrlForWord_returnsRegularImageUrlOnSuccess() {
        String body = "{\"results\":[{\"urls\":{\"regular\":\"https://images.unsplash.com/photo-1\"}}]}";
        when(restTemplate.getForEntity(any(URI.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        String url = unsplashService.getImageUrlForWord("coffee");

        assertEquals("https://images.unsplash.com/photo-1", url);
        verify(restTemplate, times(1)).getForEntity(any(URI.class), eq(String.class));
    }

    @Test
    void getImageUrlForWord_fallsBackWhenFirstRequestHasNoResults() {
        String emptyBody = "{\"results\":[]}";
        String fallbackBody = "{\"results\":[{\"urls\":{\"regular\":\"https://images.unsplash.com/fallback\"}}]}";
        when(restTemplate.getForEntity(any(URI.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(emptyBody, HttpStatus.OK))
                .thenReturn(new ResponseEntity<>(fallbackBody, HttpStatus.OK));

        String url = unsplashService.getImageUrlForWord("mountain");

        assertEquals("https://images.unsplash.com/fallback", url);
        verify(restTemplate, times(2)).getForEntity(any(URI.class), eq(String.class));
    }

    @Test
    void getImageUrlForWord_returnsNullOnNetworkError() {
        when(restTemplate.getForEntity(any(URI.class), eq(String.class)))
                .thenThrow(new RuntimeException("Connection reset"));

        assertNull(unsplashService.getImageUrlForWord("ocean"));
    }

    @Test
    void getImageUrlForWord_returnsNullOnMalformedJson() {
        when(restTemplate.getForEntity(any(URI.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>("not-json", HttpStatus.OK));

        assertNull(unsplashService.getImageUrlForWord("forest"));
    }
}
