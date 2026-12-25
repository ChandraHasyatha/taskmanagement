package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.RegisterRequest;
import com.growfin.taskmanager.dto.TokenResponse;
import com.growfin.taskmanager.exception.DuplicateResourceException;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.UserRepository;
import com.growfin.taskmanager.security.JwtService;
import com.growfin.taskmanager.security.PasswordService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;
    private final Set<Integer> administratorIds;
    private final long expirationSeconds;

    public AuthService(UserRepository userRepository,
                       PasswordService passwordService,
                       JwtService jwtService,
                       @Value("${app.security.admin-user-ids:}") String administratorIds,
                       @Value("${app.security.jwt-expiration-seconds:900}") long expirationSeconds) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
        this.administratorIds = Arrays.stream(administratorIds.split(","))
                .map(String::trim).filter(value -> !value.isEmpty())
                .map(Integer::valueOf).collect(Collectors.toUnmodifiableSet());
        this.expirationSeconds = expirationSeconds;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("A user with email " + email + " already exists");
        }
        User user = new User(request.name().trim(), email);
        user.setPasswordHash(passwordService.hash(request.password()));
        User saved = userRepository.saveAndFlush(user);
        return tokenFor(saved);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(String email, String password) {
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(AuthService::invalidCredentials);
        if (user.getPasswordHash() == null || !passwordService.matches(password, user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return tokenFor(user);
    }

    private TokenResponse tokenFor(User user) {
        return new TokenResponse(user.getId(), jwtService.issue(user.getId(), administratorIds.contains(user.getId())),
                "Bearer", expirationSeconds);
    }

    private static InvalidCredentialsException invalidCredentials() {
        return new InvalidCredentialsException();
    }

    public static class InvalidCredentialsException extends RuntimeException {
    }
}
