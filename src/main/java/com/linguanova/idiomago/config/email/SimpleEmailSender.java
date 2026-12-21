package com.linguanova.idiomago.config.email;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SimpleEmailSender implements EmailSender {

	private final JavaMailSender mailSender;
	private final String fromAddress;

	public SimpleEmailSender(
			JavaMailSender mailSender,
			@Value("${spring.mail.username:${mail.username:}}") String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	@Override
	public void sendEmail(String to, String subject, String content) {
		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
			if (fromAddress != null && !fromAddress.isBlank()) {
				helper.setFrom(fromAddress);
			}
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(content, true);
			mailSender.send(message);
		} catch (Exception e) {
			log.error("Error sending email to: {}", to, e);
		}
	}
}
