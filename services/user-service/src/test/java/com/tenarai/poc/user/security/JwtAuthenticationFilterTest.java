
package com.tenarai.poc.user.security;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private UserDetailsService userDetailsService;
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private UserDetails userDetails;

    @BeforeEach
    void setUp() {

        jwtService = mock(JwtService.class);
        userDetailsService = mock(UserDetailsService.class);

        jwtAuthenticationFilter = new JwtAuthenticationFilter(
                jwtService,
                userDetailsService
        );

        userDetails = User.builder()
                .username("abhinav@example.com")
                .password("encodedPassword")
                .authorities("ROLE_USER")
                .build();

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilter_shouldContinueWithoutAuthenticationWhenTokenMissing()
            throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        assertNotNull(filterChain.getRequest());

        verifyNoInteractions(jwtService);
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void doFilter_shouldAuthenticateUserWhenTokenIsValid()
            throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid.jwt.token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        when(jwtService.extractUsername("valid.jwt.token"))
                .thenReturn("abhinav@example.com");

        when(userDetailsService.loadUserByUsername("abhinav@example.com"))
                .thenReturn(userDetails);

        when(jwtService.isTokenValid("valid.jwt.token", userDetails))
                .thenReturn(true);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());
        assertEquals("abhinav@example.com", authentication.getName());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_USER")));

        assertNotNull(filterChain.getRequest());

        verify(jwtService).extractUsername("valid.jwt.token");
        verify(jwtService).isTokenValid("valid.jwt.token", userDetails);
        verify(userDetailsService)
                .loadUserByUsername("abhinav@example.com");
    }

    @Test
    void doFilter_shouldNotAuthenticateUserWhenTokenIsInvalid()
            throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid.jwt.token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        when(jwtService.extractUsername("invalid.jwt.token"))
                .thenReturn("abhinav@example.com");

        when(userDetailsService.loadUserByUsername("abhinav@example.com"))
                .thenReturn(userDetails);

        when(jwtService.isTokenValid("invalid.jwt.token", userDetails))
                .thenReturn(false);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        assertNotNull(filterChain.getRequest());

        verify(jwtService).extractUsername("invalid.jwt.token");
        verify(jwtService).isTokenValid("invalid.jwt.token", userDetails);
    }

    @Test
    void doFilter_shouldNotAuthenticateUserWhenTokenIsExpired()
            throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer expired.jwt.token");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        when(jwtService.extractUsername("expired.jwt.token"))
                .thenThrow(new JwtException("JWT has expired"));

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        assertNotNull(filterChain.getRequest());

        verify(jwtService).extractUsername("expired.jwt.token");

        verifyNoInteractions(userDetailsService);
    }
}
