
package com.tenarai.poc.user.controller;

import com.tenarai.poc.user.config.SecurityConfig;
import com.tenarai.poc.user.dto.request.LoginRequest;
import com.tenarai.poc.user.dto.response.LoginResponse;
import com.tenarai.poc.user.dto.response.UserResponse;
import com.tenarai.poc.user.entity.RoleName;
import com.tenarai.poc.user.exception.GlobalExceptionHandler;
import com.tenarai.poc.user.security.JwtAuthenticationFilter;
import com.tenarai.poc.user.security.JwtService;
import com.tenarai.poc.user.service.AuthService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        JwtAuthenticationFilter.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void login_shouldReturnTokenAndUserDetails() throws Exception {

        UserResponse userResponse = new UserResponse(
                1L,
                "Abhinav",
                "abhinav@example.com",
                Set.of(RoleName.ROLE_USER),
                LocalDateTime.now()
        );

        LoginResponse loginResponse = new LoginResponse(
                "sample.jwt.access.token",
                "Bearer",
                86400000L,
                userResponse
        );

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(loginResponse);

        String requestBody = """
                {
                    "email": "abhinav@example.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("sample.jwt.access.token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(86400000))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.name").value("Abhinav"))
                .andExpect(jsonPath("$.user.email")
                        .value("abhinav@example.com"))
                .andExpect(jsonPath("$.user.roles[0]")
                        .value("ROLE_USER"));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void login_shouldReturnBadRequestForInvalidEmail() throws Exception {

        String requestBody = """
                {
                    "email": "invalid-email",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.validationErrors").exists());

        verify(authService, never()).login(any(LoginRequest.class));
    }

    @Test
    void login_shouldReturnBadRequestForMissingCredentials() throws Exception {

        String requestBody = """
                {
                    "email": "",
                    "password": ""
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors").exists());

        verify(authService, never()).login(any(LoginRequest.class));
    }

    @Test
    void login_shouldReturnUnauthorizedForInvalidCredentials() throws Exception {

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid email or password"));

        String requestBody = """
                {
                    "email": "abhinav@example.com",
                    "password": "wrongpassword"
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verify(authService).login(any(LoginRequest.class));
    }
}
