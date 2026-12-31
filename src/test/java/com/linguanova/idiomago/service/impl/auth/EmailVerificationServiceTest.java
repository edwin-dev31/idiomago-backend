package com.linguanova.idiomago.service.impl.auth;

import com.linguanova.idiomago.config.email.EmailTemplateService;
import com.linguanova.idiomago.config.email.SimpleEmailSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private SimpleEmailSender emailSender;
    @Mock
    private EmailTemplateService emailTemplateService;

    @Test
    void sendVerificationEmail_buildsTemplateAndSendsEmail() {
        EmailVerificationService service = new EmailVerificationService(emailSender, emailTemplateService);
        when(emailTemplateService.buildVerificationEmail("Carlos", "tok-999")).thenReturn("<html>verify</html>");

        service.sendVerificationEmail("carlos@example.com", "Carlos", "tok-999");

        verify(emailTemplateService).buildVerificationEmail("Carlos", "tok-999");
        verify(emailSender).sendEmail("carlos@example.com", "Confirm your account in IdiomaGo", "<html>verify</html>");
    }
}
