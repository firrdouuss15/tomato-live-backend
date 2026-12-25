package com.example.demo.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_ShouldCreateUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "Test@12345"
        );

        AppUser savedUser = new AppUser();
        savedUser.setEmail("test@example.com");
        savedUser.setPasswordHash("hashedPassword");
        savedUser.setRole("ROLE_USER");
        savedUser.setEnabled(true);

        when(appUserRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Test@12345"))
                .thenReturn("hashedPassword");

        when(appUserRepository.save(any(AppUser.class)))
                .thenReturn(savedUser);

        when(jwtService.generateToken(savedUser))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.register(request);

        assertEquals("test-jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("test@example.com", response.email());
        assertEquals("ROLE_USER", response.role());

        verify(appUserRepository).save(any(AppUser.class));
    }
    @Test
    void register_ShouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "Test@12345"
        );

        when(appUserRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> authService.register(request)
        );

        assertEquals(
                "Email is already registered",
                exception.getMessage()
        );

        verify(appUserRepository, never()).save(any(AppUser.class));
    }
    @Test
    void login_ShouldAuthenticateUserSuccessfully() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "Test@12345"
        );

        AppUser user = new AppUser();
        user.setEmail("test@example.com");
        user.setPasswordHash("hashedPassword");
        user.setRole("ROLE_USER");
        user.setEnabled(true);

        when(appUserRepository.findByEmail("test@example.com"))
                .thenReturn(java.util.Optional.of(user));

        when(passwordEncoder.matches("Test@12345", "hashedPassword"))
                .thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("login-jwt-token");

        AuthResponse response = authService.login(request);

        assertEquals("login-jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("test@example.com", response.email());
        assertEquals("ROLE_USER", response.role());
    }
    @Test
    void login_ShouldRejectInvalidPassword() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "WrongPassword123"
        );

        AppUser user = new AppUser();
        user.setEmail("test@example.com");
        user.setPasswordHash("hashedPassword");
        user.setRole("ROLE_USER");
        user.setEnabled(true);

        when(appUserRepository.findByEmail("test@example.com"))
                .thenReturn(java.util.Optional.of(user));

        when(passwordEncoder.matches(
                "WrongPassword123",
                "hashedPassword"
        )).thenReturn(false);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> authService.login(request)
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(jwtService, never()).generateToken(any(AppUser.class));
    }
    @Test
    void login_ShouldRejectUnknownEmail() {

        LoginRequest request = new LoginRequest(
                "unknown@example.com",
                "Test@12345"
        );

        when(appUserRepository.findByEmail("unknown@example.com"))
                .thenReturn(java.util.Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> authService.login(request)
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(passwordEncoder, never()).matches(
                anyString(),
                anyString()
        );

        verify(jwtService, never()).generateToken(any(AppUser.class));
    }
    @Test
    void login_ShouldRejectDisabledUser() {

        LoginRequest request = new LoginRequest(
                "disabled@example.com",
                "Test@12345"
        );

        AppUser user = new AppUser();
        user.setEmail("disabled@example.com");
        user.setPasswordHash("hashedPassword");
        user.setRole("ROLE_USER");
        user.setEnabled(false);

        when(appUserRepository.findByEmail("disabled@example.com"))
                .thenReturn(java.util.Optional.of(user));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> authService.login(request)
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(passwordEncoder, never()).matches(
                anyString(),
                anyString()
        );

        verify(jwtService, never()).generateToken(any(AppUser.class));
    }
    @Test
    void register_ShouldNormalizeEmail() {

        RegisterRequest request = new RegisterRequest(
                "  TEST@EXAMPLE.COM  ",
                "Test@12345"
        );

        when(appUserRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Test@12345"))
                .thenReturn("hashedPassword");

        when(appUserRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(jwtService.generateToken(any(AppUser.class)))
                .thenReturn("normalized-jwt-token");

        AuthResponse response = authService.register(request);

        assertEquals("test@example.com", response.email());

        verify(appUserRepository).existsByEmail("test@example.com");
    }
}