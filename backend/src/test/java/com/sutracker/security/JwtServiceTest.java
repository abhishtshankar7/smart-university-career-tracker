package com.sutracker.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.sutracker.modules.user.entity.User;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-at-least-32-bytes-long-0123456789";

    private JwtService jwtService;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 900_000L);
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("student@example.com")
                .passwordHash("irrelevant-for-this-test")
                .fullName("Ada Lovelace")
                .build();
        principal = new UserPrincipal(user);
    }

    @Test
    void generatedTokenContainsTheUsersEmailAsSubject() {
        String token = jwtService.generateAccessToken(principal);

        assertThat(jwtService.extractEmail(token)).isEqualTo("student@example.com");
    }

    @Test
    void tokenIsValidForTheUserItWasIssuedTo() {
        String token = jwtService.generateAccessToken(principal);

        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void tokenIsNotValidForADifferentUser() {
        String token = jwtService.generateAccessToken(principal);
        User otherUser = User.builder()
                .id(UUID.randomUUID())
                .email("someone-else@example.com")
                .passwordHash("irrelevant")
                .fullName("Grace Hopper")
                .build();

        assertThat(jwtService.isTokenValid(token, new UserPrincipal(otherUser))).isFalse();
    }

    @Test
    void expiredTokenIsNotValid() throws InterruptedException {
        JwtService shortLivedJwtService = new JwtService(SECRET, 1L);
        String token = shortLivedJwtService.generateAccessToken(principal);
        Thread.sleep(5);

        assertThat(shortLivedJwtService.isTokenValid(token, principal)).isFalse();
    }
}
