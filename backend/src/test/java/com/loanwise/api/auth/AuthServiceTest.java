package com.loanwise.api.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.loanwise.api.common.ApiException;
import com.loanwise.api.user.AppUser;
import com.loanwise.api.user.AppUserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AppUserRepository userRepository;
    @Mock
    private ActionTokenRepository actionTokenRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenService tokenService;

    @Test
    void registrationNormalizesEmailAndStoresOnlyEncodedPassword() {
        AuthService authService = new AuthService(
                userRepository, actionTokenRepository, refreshTokenRepository, passwordEncoder, tokenService);
        when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("correct horse battery staple")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tokenService.createOpaqueToken()).thenReturn("opaque-verification-token");
        when(tokenService.hash("opaque-verification-token")).thenReturn("stored-token-hash");

        EmailAction action = authService.register(" Person@Example.com ", "correct horse battery staple");

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("person@example.com", userCaptor.getValue().getEmail());
        assertEquals("bcrypt-hash", userCaptor.getValue().getPasswordHash());
        assertEquals("person@example.com", action.email());
        verify(passwordEncoder).encode("correct horse battery staple");
    }

    @Test
    void rejectsPasswordsLongerThanBcryptByteLimit() {
        AuthService authService = new AuthService(
                userRepository, actionTokenRepository, refreshTokenRepository, passwordEncoder, tokenService);
        when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> authService.register(
                "person@example.com", "😀".repeat(19)));

        verify(userRepository, never()).save(any(AppUser.class));
        verify(passwordEncoder, never()).encode(any());
    }
}
