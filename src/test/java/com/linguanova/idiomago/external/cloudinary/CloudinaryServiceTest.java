package com.linguanova.idiomago.external.cloudinary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloudinaryServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private RestClient restClient;

    private CloudinaryService cloudinaryService;

    @BeforeEach
    void setUp() {
        CloudinaryConfig config = new CloudinaryConfig("demo-cloud", "demo-key", "demo-secret");
        cloudinaryService = new CloudinaryService(config, restClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void upload_returnsCloudinaryResponseOnSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", "img-bytes".getBytes());

        Map<String, Object> body = Map.of(
                "secure_url", "https://res.cloudinary.com/demo/avatar.png",
                "public_id", "avatars/abc123"
        );
        when(restClient.post()
                .uri(contains("/demo-cloud/image/upload"))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(any(Object.class))
                .retrieve()
                .toEntity(any(ParameterizedTypeReference.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        CloudinaryResponse response = cloudinaryService.upload(file);

        assertEquals("https://res.cloudinary.com/demo/avatar.png", response.getImageUrl());
        assertEquals("avatars/abc123", response.getPublicId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void upload_throwsOnFailureStatus() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", "img-bytes".getBytes());

        when(restClient.post()
                .uri(contains("/demo-cloud/image/upload"))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(any(Object.class))
                .retrieve()
                .toEntity(any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.BAD_REQUEST).build());

        assertThrows(IllegalStateException.class, () -> cloudinaryService.upload(file));
    }

    @Test
    void delete_postsToDestroyEndpoint() {
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        when(responseSpec.toBodilessEntity()).thenReturn(ResponseEntity.ok().build());
        when(restClient.post()
                .uri(contains("/demo-cloud/image/destroy"))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(any(Object.class))
                .retrieve())
                .thenReturn(responseSpec);

        cloudinaryService.delete("avatars/old123");

        verify(responseSpec).toBodilessEntity();
    }
}
