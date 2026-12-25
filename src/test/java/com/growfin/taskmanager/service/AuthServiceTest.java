package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.RegisterRequest;
import com.growfin.taskmanager.dto.TokenResponse;
import com.growfin.taskmanager.exception.DuplicateResourceException;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.UserRepository;
import com.growfin.taskmanager.security.JwtService;
import com.growfin.taskmanager.security.PasswordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private UserRepository users;
    private PasswordService passwords;
    private JwtService jwt;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        passwords = new PasswordService();
        jwt = mock(JwtService.class);
        auth = new AuthService(users, passwords, jwt, "1, 2", 900);
    }

    @Test
    void registersUserAndIssuesNonAdminToken() {
        when(users.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(3);
            return user;
        });
        when(jwt.issue(3, false)).thenReturn("signed-token");
        TokenResponse response = auth.register(new RegisterRequest(" New ",
                "New@Example.com", "a-long-safe-password"));
        assertEquals(3, response.userId());
        assertEquals("signed-token", response.accessToken());
        assertEquals(900, response.expiresIn());
        verify(users).saveAndFlush(any(User.class));
    }

    @Test
    void registrationRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("new@example.com")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> auth.register(
                new RegisterRequest("New", "New@Example.com", "a-long-safe-password")));
        verify(users, never()).saveAndFlush(any(User.class));
    }

    @Test
    void loginIssuesAdministratorTokenOnlyForConfiguredId() {
        User user = user(1, passwords.hash("a-long-safe-password"));
        when(users.findByEmailIgnoreCase("new@example.com")).thenReturn(Optional.of(user));
        when(jwt.issue(1, true)).thenReturn("admin-token");
        assertEquals("admin-token", auth.login("new@example.com", "a-long-safe-password").accessToken());
        verify(jwt).issue(1, true);
    }

    @Test
    void loginRejectsWrongPasswordAndLegacyUserWithoutPassword() {
        User user = user(3, passwords.hash("a-long-safe-password"));
        when(users.findByEmailIgnoreCase("new@example.com")).thenReturn(Optional.of(user));
        assertThrows(AuthService.InvalidCredentialsException.class,
                () -> auth.login("new@example.com", "wrong-password"));
        user.setPasswordHash(null);
        assertThrows(AuthService.InvalidCredentialsException.class,
                () -> auth.login("new@example.com", "a-long-safe-password"));
        when(users.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(AuthService.InvalidCredentialsException.class,
                () -> auth.login("missing@example.com", "a-long-safe-password"));
    }

    private User user(int id, String passwordHash) {
        User user = new User("New", "new@example.com");
        user.setId(id);
        user.setPasswordHash(passwordHash);
        return user;
    }
}
