package com.connectx.service;

import com.connectx.dto.request.LoginRequest;
import com.connectx.dto.request.RegisterRequest;
import com.connectx.dto.response.AuthResponse;
import com.connectx.entity.User;
import com.connectx.enums.UserStatus;
import com.connectx.exception.BadRequestException;
import com.connectx.exception.DuplicateResourceException;
import com.connectx.repository.UserRepository;
import com.connectx.security.JwtService;
import com.connectx.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setUsername("alice");
        registerRequest.setEmail("Alice@Example.com");
        registerRequest.setPassword("secret123");
        registerRequest.setConfirmPassword("secret123");
    }

    @Test
    void registerSuccessHashesPasswordAndReturnsToken() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.register(registerRequest);

        assertEquals("jwt-token", response.getToken());
        assertEquals("alice", response.getUser().getUsername());
        assertEquals("alice@example.com", response.getUser().getEmail());
        verify(passwordEncoder).encode("secret123");
    }

    @Test
    void registerFailsWhenPasswordsMismatch() {
        registerRequest.setConfirmPassword("different");
        assertThrows(BadRequestException.class, () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerFailsOnDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> authService.register(registerRequest));
    }

    @Test
    void loginUpdatesStatusAndReturnsJwt() {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("Alice@Example.com");
        loginRequest.setPassword("secret123");

        User existing = new User();
        existing.setId(1L);
        existing.setUsername("alice");
        existing.setEmail("alice@example.com");
        existing.setPassword("$2a$10$hashed");
        existing.setStatus(UserStatus.OFFLINE);

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(loginRequest);

        assertEquals("jwt-token", response.getToken());
        assertEquals(UserStatus.ONLINE, response.getUser().getStatus());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }
}
