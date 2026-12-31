package com.linguanova.idiomago.external.cloudinary;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

import static com.linguanova.idiomago.util.constants.AppRoutes.CLOUDYNARY_URL;

@Service
public class CloudinaryService {

    private final CloudinaryConfig cloudinaryConfig;
    private final RestClient restClient;

    public CloudinaryService(CloudinaryConfig cloudinaryConfig, RestClient restClient) {
        this.cloudinaryConfig = cloudinaryConfig;
        this.restClient = restClient;
    }

    public CloudinaryResponse upload(MultipartFile file) throws IOException {
        long timestamp = System.currentTimeMillis() / 1000;
        String folder = "avatars";

        String signatureRaw = "folder=" + folder + "&timestamp=" + timestamp + cloudinaryConfig.getApiSecret();
        String signature = sha1Hex(signatureRaw);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", file.getResource());
        body.add("api_key", cloudinaryConfig.getApiKey());
        body.add("timestamp", timestamp);
        body.add("folder", folder);
        body.add("signature", signature);

        String uploadUrl = CLOUDYNARY_URL + cloudinaryConfig.getCloudName() + "/image/upload";
        ResponseEntity<Map<String, Object>> response = restClient.post()
                .uri(uploadUrl)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            Map<String, Object> data = response.getBody();
            return new CloudinaryResponse(
                    data.get("secure_url").toString(),
                    data.get("public_id").toString()
            );
        }

        throw new IllegalStateException("Cloudinary upload failed: " + response.getStatusCode());
    }

    public void delete(String publicId) {
        long timestamp = System.currentTimeMillis() / 1000;
        String signatureRaw = "public_id=" + publicId + "&timestamp=" + timestamp + cloudinaryConfig.getApiSecret();
        String signature = sha1Hex(signatureRaw);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("public_id", publicId);
        body.add("api_key", cloudinaryConfig.getApiKey());
        body.add("timestamp", timestamp);
        body.add("signature", signature);

        String deleteUrl = CLOUDYNARY_URL + cloudinaryConfig.getCloudName() + "/image/destroy";
        restClient.post()
                .uri(deleteUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private static String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1"); // NOSONAR S4830: SHA-1 is required by Cloudinary API
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 algorithm unavailable", e);
        }
    }
}
