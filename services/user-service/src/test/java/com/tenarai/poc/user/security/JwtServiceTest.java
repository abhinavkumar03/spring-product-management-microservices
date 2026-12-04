package com.tenarai.poc.user.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        String secret = Base64.getEncoder().encodeToString(
                "01234567890123456789012345678901"
                        .getBytes(StandardCharsets.UTF_8)
        );

        ReflectionTestUtils.setField(jwtService, "secret", secret);
        ReflectionTestUtils.setField(jwtService, "expirationMs", 3600000L);

        userDetails = User.withUsername("abhinav@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();
    }

    @Test
    void generateToken_shouldGenerateValidJwt() {
        String token = jwtService.generateToken(userDetails);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("abhinav@example.com", jwtService.extractUsername(token));
    }

    @Test
    void isTokenValid_shouldReturnTrueForMatchingUser() {
        String token = jwtService.generateToken(userDetails);

        assertTrue(jwtService.isTokenValid(token, userDetails));
    }

    @Test
    void isTokenValid_shouldReturnFalseForDifferentUser() {
        String token = jwtService.generateToken(userDetails);

        UserDetails differentUser = User.withUsername("other@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();

        assertFalse(jwtService.isTokenValid(token, differentUser));
    }

    @Test
    void getExpirationMs_shouldReturnConfiguredExpiration() {
        assertEquals(3600000L, jwtService.getExpirationMs());
    }
}