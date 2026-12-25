package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.*;
import com.growfin.taskmanager.service.UserService;
import com.growfin.taskmanager.security.AuthenticatedUser;
import com.growfin.taskmanager.security.JwtAuthenticationFilter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody UserRequest request,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUser(request));
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        return ResponseEntity.ok(List.of(userService.getUserById(user.userId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Integer id,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        requireOwnUser(id, user);
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Integer id,
            @Valid @RequestBody UserRequest request,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        requireOwnUser(id, user);
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        requireOwnUser(id, user);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    private void requireOwnUser(Integer requestedId, AuthenticatedUser user) {
        if (!requestedId.equals(user.userId())) {
            throw new com.growfin.taskmanager.exception.ResourceNotFoundException("User", requestedId);
        }
    }
}


