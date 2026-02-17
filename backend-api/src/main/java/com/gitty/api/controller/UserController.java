package com.gitty.api.controller;

import com.gitty.api.dto.user.UpdateUserRequest;
import com.gitty.api.dto.user.UserResponse;
import com.gitty.api.dto.user.UserSearchResponse;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser() {
        User user = SecurityContextHelper.getCurrentUser();
        return ResponseEntity.ok(toUserResponse(user));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserResponse> updateCurrentUser(@Valid @RequestBody UpdateUserRequest request) {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        log.info("Updating user profile: userId={}", userId);

        User user = userService.updateUser(userId, request);
        return ResponseEntity.ok(toUserResponse(user));
    }

    @GetMapping
    public ResponseEntity<UserSearchResponse> searchUsers(@RequestParam(name = "q", required = false) String query) {
        log.debug("Searching users: query={}", query);

        List<UserResponse> users = userService.searchUsers(query).stream()
                .map(this::toUserResponse)
                .toList();

        return ResponseEntity.ok(new UserSearchResponse(users, users.size()));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID userId) {
        return userService.findById(userId)
                .map(user -> ResponseEntity.ok(toUserResponse(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getAvatarUrl(),
                user.getCreatedAt());
    }
}
