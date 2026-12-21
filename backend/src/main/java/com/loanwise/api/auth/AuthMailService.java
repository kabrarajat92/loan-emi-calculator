package com.loanwise.api.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AuthMailService {
    private final JavaMailSender mailSender;
    private final String sender;
    private final String frontendUrl;

    public AuthMailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String sender,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.sender = sender;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public void sendVerification(EmailAction action) {
        send(action.email(), "Verify your LoanWise account",
                "Verify your email address: " + frontendUrl + "/verify-email?token=" + action.rawToken());
    }

    public void sendPasswordReset(EmailAction action) {
        send(action.email(), "Reset your LoanWise password",
                "Choose a new password: " + frontendUrl + "/reset-password?token=" + action.rawToken());
    }

    private void send(String recipient, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body + "\n\nIf you did not request this, you can ignore this email.");
        mailSender.send(message);
    }
}
