package com.loanwise.api.auth;

import java.util.UUID;

public record AuthResponse(UUID userId, String email, String accessToken, long expiresInSeconds) {
}
