package com.tenarai.poc.user.service;

import com.tenarai.poc.user.dto.request.LoginRequest;
import com.tenarai.poc.user.dto.response.LoginResponse;
import com.tenarai.poc.user.entity.Role;
import com.tenarai.poc.user.entity.RoleName;
import com.tenarai.poc.user.entity.User;
import com.tenarai.poc.user.repository.UserRepository;
import com.tenarai.poc.user.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void login_shouldReturnTokenAndUserDetails() {
        LoginRequest request = new LoginRequest();
        request.setEmail(" ABHINAV@EXAMPLE.COM ");
        request.setPassword("password123");

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("abhinav@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();

        Authentication authentication = mock(Authentication.class);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(jwtService.generateToken(userDetails)).thenReturn("test-jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        User user = new User();
        user.setId(1L);
        user.setName("Abhinav");
        user.setEmail("abhinav@example.com");
        user.setRoles(Set.of(new Role(RoleName.ROLE_USER)));

        when(userRepository.findByEmail("abhinav@example.com"))
                .thenReturn(Optional.of(user));

        LoginResponse response = authService.login(request);

        assertEquals("test-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(3600L, response.getExpiresIn());

        assertEquals(1L, response.getUser().getId());
        assertEquals("Abhinav", response.getUser().getName());
        assertEquals("abhinav@example.com", response.getUser().getEmail());
        assertEquals(Set.of(RoleName.ROLE_USER), response.getUser().getRoles());

        verify(authenticationManager).authenticate(
                argThat(token ->
                        token.getPrincipal().equals("abhinav@example.com")
                                && token.getCredentials().equals("password123")
                )
        );

        verify(jwtService).generateToken(userDetails);
    }

    @Test
    void login_shouldRejectInvalidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("abhinav@example.com");
        request.setPassword("wrong-password");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(userRepository, never()).findByEmail(anyString());
        verify(jwtService, never()).generateToken(any(UserDetails.class));
    }

    @Test
    void login_shouldFailWhenAuthenticatedUserCannotBeFound() {
        LoginRequest request = new LoginRequest();
        request.setEmail("abhinav@example.com");
        request.setPassword("password123");

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("abhinav@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();

        Authentication authentication = mock(Authentication.class);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(jwtService.generateToken(userDetails)).thenReturn("test-jwt-token");
        when(userRepository.findByEmail("abhinav@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> authService.login(request)
        );
    }
}