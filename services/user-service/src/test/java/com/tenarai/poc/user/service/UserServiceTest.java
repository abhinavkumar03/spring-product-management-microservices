package com.tenarai.poc.user.service;

import com.tenarai.poc.user.dto.request.UserRegistrationRequest;
import com.tenarai.poc.user.dto.response.UserResponse;
import com.tenarai.poc.user.entity.Role;
import com.tenarai.poc.user.entity.RoleName;
import com.tenarai.poc.user.entity.User;
import com.tenarai.poc.user.repository.RoleRepository;
import com.tenarai.poc.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = new Role(RoleName.ROLE_USER);
    }

    @Test
    void registerUser_shouldRegisterUserSuccessfully() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setName(" Abhinav Kumar ");
        request.setEmail(" ABHINAV@EXAMPLE.COM ");
        request.setPassword("password123");

        when(userRepository.existsByEmail("abhinav@example.com"))
                .thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_USER))
                .thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("password123"))
                .thenReturn("encoded-password");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.registerUser(request);

        assertEquals("Abhinav Kumar", response.getName());
        assertEquals("abhinav@example.com", response.getEmail());
        assertEquals(Set.of(RoleName.ROLE_USER), response.getRoles());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals("Abhinav Kumar", savedUser.getName());
        assertEquals("abhinav@example.com", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPassword());
        assertTrue(savedUser.getEnabled());
        assertEquals(Set.of(userRole), savedUser.getRoles());

        verify(passwordEncoder).encode("password123");
    }

    @Test
    void registerUser_shouldRejectDuplicateEmail() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setName("Abhinav");
        request.setEmail("abhinav@example.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("abhinav@example.com"))
                .thenReturn(true);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> userService.registerUser(request)
        );

        assertEquals("Email is already registered", exception.getMessage());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registerUser_shouldFailWhenDefaultRoleDoesNotExist() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setName("Abhinav");
        request.setEmail("abhinav@example.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("abhinav@example.com"))
                .thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_USER))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> userService.registerUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getUserProfile_shouldReturnUserProfile() {
        User user = createUser(1L, "Abhinav", "abhinav@example.com");

        when(userRepository.findByEmail("abhinav@example.com"))
                .thenReturn(Optional.of(user));

        UserResponse response =
                userService.getUserProfile("abhinav@example.com");

        assertEquals(1L, response.getId());
        assertEquals("Abhinav", response.getName());
        assertEquals("abhinav@example.com", response.getEmail());
        assertEquals(Set.of(RoleName.ROLE_USER), response.getRoles());
    }

    @Test
    void getUserProfile_shouldThrowWhenUserDoesNotExist() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userService.getUserProfile("missing@example.com")
        );
    }

    @Test
    void getAllUsers_shouldReturnAllUsers() {
        User firstUser = createUser(1L, "Abhinav", "abhinav@example.com");
        User secondUser = createUser(2L, "Rahul", "rahul@example.com");

        when(userRepository.findAll())
                .thenReturn(List.of(firstUser, secondUser));

        List<UserResponse> responses = userService.getAllUsers();

        assertEquals(2, responses.size());
        assertEquals("Abhinav", responses.get(0).getName());
        assertEquals("Rahul", responses.get(1).getName());
    }

    private User createUser(Long id, String name, String email) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setPassword("encoded-password");
        user.setEnabled(true);
        user.setRoles(Set.of(userRole));
        return user;
    }
}