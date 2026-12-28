package org.magasbook.user.controller;

import java.security.Principal;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.user.dto.request.CreateUserRequest;
import org.magasbook.user.dto.request.UpdateUserRequest;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/create")
    public UserResponse createProfile(Principal principal, @Valid @RequestBody CreateUserRequest request) {
        return userService.createProfile(UUID.fromString(principal.getName()), request);
    }

    @GetMapping("/{id}")
    public UserResponse getProfile(Principal principal, @PathVariable("id") UUID accountId) {
        return userService.getProfile(UUID.fromString(principal.getName()), accountId);
    }

    @PutMapping("/update-user")
    public void updateProfile(Principal principal, @Valid @RequestBody UpdateUserRequest request) {
        userService.updateProfile(UUID.fromString(principal.getName()), request);
    }
}
