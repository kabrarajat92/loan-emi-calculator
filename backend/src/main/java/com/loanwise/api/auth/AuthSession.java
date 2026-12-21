package com.loanwise.api.auth;

public record AuthSession(AuthResponse response, String refreshToken) {
}
