package com.loanwise.api.auth;

import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class AuthMailService {
    private final JavaMailSender mailSender;
    private final RestClient restClient;
    private final String sender;
    private final String senderName;
    private final String transport;
    private final String apiKey;
    private final String frontendUrl;

    public AuthMailService(
            JavaMailSender mailSender,
            RestClient.Builder restClientBuilder,
            @Value("${app.mail.from}") String sender,
            @Value("${app.mail.sender-name:LoanWise}") String senderName,
            @Value("${app.mail.transport:smtp}") String transport,
            @Value("${app.mail.api-key:}") String apiKey,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.restClient = restClientBuilder.baseUrl("https://api.brevo.com").build();
        this.sender = sender;
        this.senderName = senderName;
        this.transport = transport.toLowerCase(Locale.ROOT);
        this.apiKey = apiKey;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");

        if (!this.transport.equals("smtp") && !this.transport.equals("brevo")) {
            throw new IllegalArgumentException("MAIL_TRANSPORT must be either smtp or brevo");
        }
        if (this.transport.equals("brevo") && this.apiKey.isBlank()) {
            throw new IllegalStateException("BREVO_API_KEY is required when MAIL_TRANSPORT=brevo");
        }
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
        String text = body + "\n\nIf you did not request this, you can ignore this email.";
        if (transport.equals("brevo")) {
            BrevoEmail email = new BrevoEmail(
                    new BrevoSender(senderName, sender),
                    List.of(new BrevoRecipient(recipient)),
                    subject,
                    toHtml(text),
                    text);
            restClient.post()
                    .uri("/v3/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(email)
                    .retrieve()
                    .toBodilessEntity();
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

    private String toHtml(String text) {
        return "<p>" + text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("\n", "<br>")
                + "</p>";
    }

    private record BrevoEmail(
            BrevoSender sender,
            List<BrevoRecipient> to,
            String subject,
            String htmlContent,
            String textContent) {
    }

    private record BrevoSender(String name, String email) {
    }

    private record BrevoRecipient(String email) {
    }
}
