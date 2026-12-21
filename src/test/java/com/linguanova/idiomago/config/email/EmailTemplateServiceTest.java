package com.linguanova.idiomago.config.email;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmailTemplateServiceTest {

    @Test
    void buildVerificationEmail_includesUserNameAndVerificationLink() {
        EmailTemplateService service = new EmailTemplateService("https://api.idiomago.app/idiomago");

        String html = service.buildVerificationEmail("Maria", "jwt-token-123");

        assertTrue(html.contains("Welcome to IdiomaGo, Maria!"));
        assertTrue(html.contains("https://api.idiomago.app/idiomago/auth/verify-email?token=jwt-token-123"));
        assertTrue(html.contains("Confirm email"));
    }
}
