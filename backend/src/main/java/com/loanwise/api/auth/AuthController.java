package com.loanwise.api.auth;

import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {
    private static final String REFRESH_COOKIE = "loanwise_refresh";
    private final AuthService authService;
    private final AuthMailService mailService;
    private final TokenService tokenService;
    private final boolean secureCookie;

    public AuthController(
            AuthService authService,
            AuthMailService mailService,
            TokenService tokenService,
            @Value("${app.cookie.secure}") boolean secureCookie) {
        this.authService = authService;
        this.mailService = mailService;
        this.tokenService = tokenService;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request) {
        mailService.sendVerification(authService.register(request.email(), request.password()));
        return ResponseEntity.accepted().body(Map.of("message", "Check your email to verify your account."));
    }

    @PostMapping("/auth/verify-email")
    public Map<String, String> verifyEmail(@Valid @RequestBody TokenRequest request) {
        authService.verifyEmail(request.token());
        return Map.of("message", "Email verified. You can now sign in.");
    }

    @PostMapping("/auth/resend-verification")
    public ResponseEntity<Map<String, String>> resendVerification(@Valid @RequestBody EmailRequest request) {
        authService.resendVerification(request.email()).ifPresent(mailService::sendVerification);
        return ResponseEntity.accepted().body(Map.of("message", "If the account needs verification, an email was sent."));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return sessionResponse(authService.login(request.email(), request.password()));
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return sessionResponse(authService.refresh(refreshToken));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, String>> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
                .body(Map.of("message", "Signed out."));
    }

    @PostMapping("/auth/password-reset")
    public ResponseEntity<Map<String, String>> requestPasswordReset(@Valid @RequestBody EmailRequest request) {
        authService.requestPasswordReset(request.email()).ifPresent(mailService::sendPasswordReset);
        return ResponseEntity.accepted().body(Map.of("message", "If the account exists, password reset instructions were sent."));
    }

    @PostMapping("/auth/password-reset/confirm")
    public Map<String, String> resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        authService.resetPassword(request.token(), request.password());
        return Map.of("message", "Password updated. Sign in with your new password.");
    }

    @GetMapping("/me")
    public Map<String, String> currentUser(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("id", jwt.getSubject(), "email", jwt.getClaimAsString("email"));
    }

    private ResponseEntity<AuthResponse> sessionResponse(AuthSession session) {
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, refreshCookie(
                        session.refreshToken(), tokenService.refreshTokenLifetime()).toString())
                .body(session.response());
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(maxAge)
                .build();
    }
}
