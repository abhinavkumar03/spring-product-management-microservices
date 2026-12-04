
package com.tenarai.poc.user.controller;

import com.tenarai.poc.user.config.SecurityConfig;
import com.tenarai.poc.user.dto.request.UserRegistrationRequest;
import com.tenarai.poc.user.dto.response.UserResponse;
import com.tenarai.poc.user.entity.RoleName;
import com.tenarai.poc.user.exception.GlobalExceptionHandler;
import com.tenarai.poc.user.security.JwtAuthenticationFilter;
import com.tenarai.poc.user.security.JwtService;
import com.tenarai.poc.user.service.UserService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        JwtAuthenticationFilter.class
})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void registerUser_shouldReturnCreatedResponse() throws Exception {

        UserResponse response = new UserResponse(
                1L,
                "Abhinav",
                "abhinav@example.com",
                Set.of(RoleName.ROLE_USER),
                LocalDateTime.now()
        );

        when(userService.registerUser(any(UserRegistrationRequest.class)))
                .thenReturn(response);

        String requestBody = """
                {
                    "name": "Abhinav",
                    "email": "abhinav@example.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Abhinav"))
                .andExpect(jsonPath("$.email").value("abhinav@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));

        verify(userService).registerUser(any(UserRegistrationRequest.class));
    }

    @Test
    void registerUser_shouldReturnBadRequestForInvalidInput() throws Exception {

        String requestBody = """
                {
                    "name": "",
                    "email": "invalid-email",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.validationErrors").exists());

        verify(userService, never()).registerUser(any(UserRegistrationRequest.class));
    }

    @Test
    @WithMockUser(username = "abhinav@example.com")
    void getMyProfile_shouldReturnAuthenticatedUserProfile() throws Exception {

        UserResponse response = new UserResponse(
                1L,
                "Abhinav",
                "abhinav@example.com",
                Set.of(RoleName.ROLE_USER),
                LocalDateTime.now()
        );

        when(userService.getUserProfile("abhinav@example.com"))
                .thenReturn(response);

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Abhinav"))
                .andExpect(jsonPath("$.email").value("abhinav@example.com"));

        verify(userService).getUserProfile("abhinav@example.com");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllUsers_shouldAllowAdmin() throws Exception {

        UserResponse response = new UserResponse(
                1L,
                "Abhinav",
                "abhinav@example.com",
                Set.of(RoleName.ROLE_USER),
                LocalDateTime.now()
        );

        when(userService.getAllUsers()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Abhinav"))
                .andExpect(jsonPath("$[0].email").value("abhinav@example.com"));

        verify(userService).getAllUsers();
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllUsers_shouldForbidNormalUser() throws Exception {

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden());

        verify(userService, never()).getAllUsers();
    }
}
