package com.loanwise.api.auth;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

class AuthMailServiceTest {
    @Test
    void sendsVerificationEmailThroughBrevoApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthMailService service = new AuthMailService(
                null,
                builder,
                "verified@example.com",
                "LoanWise",
                "brevo",
                "test-api-key",
                "https://loanwise.example");

        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-api-key"))
                .andExpect(content().json("""
                        {
                          "sender": {"name": "LoanWise", "email": "verified@example.com"},
                          "to": [{"email": "person@example.com"}],
                          "subject": "Verify your LoanWise account",
                          "htmlContent": "<p>Verify your email address: https://loanwise.example/verify-email?token=token123<br><br>If you did not request this, you can ignore this email.</p>",
                          "textContent": "Verify your email address: https://loanwise.example/verify-email?token=token123\\n\\nIf you did not request this, you can ignore this email."
                        }
                        """))
                .andRespond(withStatus(HttpStatus.CREATED));

        service.sendVerification(new EmailAction("person@example.com", "token123"));

        server.verify();
    }

    @Test
    void surfacesBrevoApiFailures() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthMailService service = new AuthMailService(
                null,
                builder,
                "verified@example.com",
                "LoanWise",
                "brevo",
                "test-api-key",
                "https://loanwise.example");
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(RestClientResponseException.class,
                () -> service.sendPasswordReset(new EmailAction("person@example.com", "reset123")));

        server.verify();
    }

    @Test
    void rejectsBrevoTransportWithoutApiKey() {
        assertThrows(IllegalStateException.class, () -> new AuthMailService(
                null,
                RestClient.builder(),
                "verified@example.com",
                "LoanWise",
                "brevo",
                "",
                "https://loanwise.example"));
    }

    @Test
    void keepsSmtpAsTheDefaultTransport() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        AuthMailService service = new AuthMailService(
                mailSender,
                RestClient.builder(),
                "verified@example.com",
                "LoanWise",
                "smtp",
                "",
                "https://loanwise.example");

        service.sendVerification(new EmailAction("person@example.com", "token123"));

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}
