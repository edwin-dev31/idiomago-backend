package com.linguanova.idiomago.external.cloudinary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloudinaryServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private CloudinaryService cloudinaryService;

    @BeforeEach
    void setUp() {
        CloudinaryConfig config = new CloudinaryConfig("demo-cloud", "demo-key", "demo-secret");
        cloudinaryService = new CloudinaryService(config, restTemplate);
    }

    @Test
    void upload_returnsCloudinaryResponseOnSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", "img-bytes".getBytes());

        Map<String, Object> body = Map.of(
                "secure_url", "https://res.cloudinary.com/demo/avatar.png",
                "public_id", "avatars/abc123"
        );
        when(restTemplate.postForEntity(contains("/demo-cloud/image/upload"), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        CloudinaryResponse response = cloudinaryService.upload(file);

        assertEquals("https://res.cloudinary.com/demo/avatar.png", response.getImageUrl());
        assertEquals("avatars/abc123", response.getPublicId());
    }

    @Test
    void upload_throwsOnFailureStatus() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", "img-bytes".getBytes());

        when(restTemplate.postForEntity(contains("/demo-cloud/image/upload"), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(null, HttpStatus.BAD_REQUEST));

        assertThrows(IllegalStateException.class, () -> cloudinaryService.upload(file));
    }

    @Test
    void delete_postsToDestroyEndpoint() {
        when(restTemplate.postForEntity(contains("/demo-cloud/image/destroy"), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(Map.of("result", "ok"), HttpStatus.OK));

        cloudinaryService.delete("avatars/old123");

        verify(restTemplate).postForEntity(contains("/demo-cloud/image/destroy"), any(HttpEntity.class), eq(Map.class));
    }
}
