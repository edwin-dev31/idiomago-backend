package com.linguanova.idiomago.config.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmailTemplateService {

    private final String backendBaseUrl;

    public EmailTemplateService(
            @Value("${app.backend.base-url:http://localhost:1731/idiomago}") String backendBaseUrl) {
        this.backendBaseUrl = backendBaseUrl;
    }

    public String buildVerificationEmail(String userName, String token) {
        String url = backendBaseUrl + "/auth/verify-email?token=" + token;

        return """
            <html>
            <body style="font-family: Arial, sans-serif; background-color: #f4f4f4; padding: 20px;">
                <div style="max-width: 600px; margin: auto; background-color: #fff; padding: 30px; border-radius: 8px;">
                    <h2 style="color: #2c3e50;">Welcome to IdiomaGo, %s!</h2>
                    <p style="font-size: 16px;">Thank you for signing up. To activate your account, please click the button below:</p>
                    <p style="text-align: center; margin: 30px 0;">
                        <a href="%s" style="background-color: #3498db; color: white; padding: 12px 25px; text-decoration: none; border-radius: 5px;">Confirm email</a>
                    </p>
                    <p style="font-size: 14px; color: #555;">If you did not sign up, you can ignore this email.</p>
                </div>
            </body>
            </html>
        """.formatted(userName, url);
    }
}
