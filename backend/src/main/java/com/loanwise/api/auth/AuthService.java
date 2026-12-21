package com.loanwise.api.auth;

import com.loanwise.api.common.ApiException;
import com.loanwise.api.user.AppUser;
import com.loanwise.api.user.AppUserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final String VERIFY_EMAIL = "VERIFY_EMAIL";
    private static final String RESET_PASSWORD = "RESET_PASSWORD";
    private final AppUserRepository userRepository;
    private final ActionTokenRepository actionTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(
            AppUserRepository userRepository,
            ActionTokenRepository actionTokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService) {
        this.userRepository = userRepository;
        this.actionTokenRepository = actionTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public EmailAction register(String email, String password) {
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        AppUser user = userRepository.save(new AppUser(normalizedEmail, encodePassword(password)));
        return createActionToken(user, VERIFY_EMAIL, java.time.Duration.ofHours(24));
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        ActionToken token = findValidActionToken(rawToken, VERIFY_EMAIL);
        AppUser user = token.getUser();
        user.setEmailVerified(true);
        actionTokenRepository.deleteByUser_IdAndPurpose(user.getId(), VERIFY_EMAIL);
    }

    @Transactional
    public Optional<EmailAction> resendVerification(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
                .filter(user -> !user.isEmailVerified())
                .map(user -> createActionToken(user, VERIFY_EMAIL, java.time.Duration.ofHours(24)));
    }

    @Transactional
    public AuthSession login(String email, String password) {
        AppUser user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        if (!passwordEncoder.matches(password, user.getPasswordHash()) || !user.isEmailVerified()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password, or verify your email first.");
        }

        refreshTokenRepository.deleteByUser_IdAndExpiresAtBefore(user.getId(), Instant.now());
        String refreshToken = tokenService.createOpaqueToken();
        refreshTokenRepository.save(new RefreshToken(
                user,
                tokenService.hash(refreshToken),
                Instant.now().plus(tokenService.refreshTokenLifetime())));
        return createSession(user, refreshToken);
    }

    @Transactional
    public AuthSession refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Sign in again to continue.");
        }
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenService.hash(rawRefreshToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sign in again to continue."));
        if (!storedToken.getExpiresAt().isAfter(Instant.now()) || !storedToken.getUser().isEmailVerified()) {
            refreshTokenRepository.delete(storedToken);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Sign in again to continue.");
        }

        String nextRefreshToken = tokenService.createOpaqueToken();
        storedToken.rotate(
                tokenService.hash(nextRefreshToken),
                Instant.now().plus(tokenService.refreshTokenLifetime()));
        return createSession(storedToken.getUser(), nextRefreshToken);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.deleteByTokenHash(tokenService.hash(rawRefreshToken));
        }
    }

    @Transactional
    public Optional<EmailAction> requestPasswordReset(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
                .filter(AppUser::isEmailVerified)
                .map(user -> createActionToken(user, RESET_PASSWORD, java.time.Duration.ofHours(1)));
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        ActionToken token = findValidActionToken(rawToken, RESET_PASSWORD);
        AppUser user = token.getUser();
        user.setPasswordHash(encodePassword(newPassword));
        actionTokenRepository.deleteByUser_Id(user.getId());
        refreshTokenRepository.deleteByUser_Id(user.getId());
    }

    private AuthSession createSession(AppUser user, String refreshToken) {
        return new AuthSession(
                new AuthResponse(user.getId(), user.getEmail(), tokenService.createAccessToken(user),
                        tokenService.accessTokenLifetime().toSeconds()),
                refreshToken);
    }

    private EmailAction createActionToken(AppUser user, String purpose, java.time.Duration lifetime) {
        actionTokenRepository.deleteByUser_IdAndPurpose(user.getId(), purpose);
        String rawToken = tokenService.createOpaqueToken();
        actionTokenRepository.save(new ActionToken(
                user, tokenService.hash(rawToken), purpose, Instant.now().plus(lifetime)));
        return new EmailAction(user.getEmail(), rawToken);
    }

    private ActionToken findValidActionToken(String rawToken, String purpose) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The link is invalid or has expired.");
        }
        ActionToken token = actionTokenRepository.findByTokenHashAndPurpose(tokenService.hash(rawToken), purpose)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "The link is invalid or has expired."));
        if (!token.getExpiresAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The link is invalid or has expired.");
        }
        return token;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String encodePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes.");
        }
        return passwordEncoder.encode(password);
    }
}
