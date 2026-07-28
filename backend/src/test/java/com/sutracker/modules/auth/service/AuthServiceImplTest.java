package com.sutracker.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sutracker.modules.auth.dto.AuthResponse;
import com.sutracker.modules.auth.dto.LoginRequest;
import com.sutracker.modules.auth.dto.RegisterRequest;
import com.sutracker.modules.auth.exception.EmailAlreadyExistsException;
import com.sutracker.modules.user.entity.User;
import com.sutracker.modules.user.repository.UserRepository;
import com.sutracker.security.JwtService;
import com.sutracker.security.UserPrincipal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtService, authenticationManager);
    }

    @Test
    void registerCreatesUserAndReturnsAccessToken() {
        RegisterRequest request = new RegisterRequest("student@example.com", "password123", "Ada Lovelace");
        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(jwtService.generateAccessToken(any())).thenReturn("fake.jwt.token");
        when(jwtService.getAccessTokenExpirationMs()).thenReturn(900_000L);

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("fake.jwt.token");
        assertThat(response.email()).isEqualTo("student@example.com");
        assertThat(response.fullName()).isEqualTo("Ada Lovelace");

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getPasswordHash()).isEqualTo("hashed-password");
    }

    @Test
    void registerWithExistingEmailThrows() {
        RegisterRequest request = new RegisterRequest("student@example.com", "password123", "Ada Lovelace");
        when(userRepository.existsByEmail("student@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void loginWithValidCredentialsReturnsAccessToken() {
        LoginRequest request = new LoginRequest("student@example.com", "password123");
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("student@example.com")
                .passwordHash("hashed-password")
                .fullName("Ada Lovelace")
                .build();
        UserPrincipal principal = new UserPrincipal(user);
        when(authenticationManager.authenticate(any()))
                .thenReturn(new TestingAuthenticationToken(principal, null));
        when(jwtService.generateAccessToken(principal)).thenReturn("fake.jwt.token");
        when(jwtService.getAccessTokenExpirationMs()).thenReturn(900_000L);

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("fake.jwt.token");
        assertThat(response.userId()).isEqualTo(user.getId());
    }

    @Test
    void loginWithInvalidCredentialsPropagatesException() {
        LoginRequest request = new LoginRequest("student@example.com", "wrong-password");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }
}
