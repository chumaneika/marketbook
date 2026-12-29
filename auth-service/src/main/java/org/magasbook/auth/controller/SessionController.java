package org.magasbook.auth.controller;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.auth.dto.request.ChangePasswordRequest;
import org.magasbook.auth.dto.response.SessionResponse;
import org.magasbook.auth.security.JwtVerification;
import org.magasbook.auth.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class SessionController {
    private final AuthService authService;

    @GetMapping("/sessions")
    public List<SessionResponse> getActiveSessions(@AuthenticationPrincipal Jwt jwt) {
        return authService.getActiveSessions(UUID.fromString(jwt.getSubject()), sessionId(jwt));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal Jwt jwt) {
        authService.logout(UUID.fromString(jwt.getSubject()), sessionId(jwt));
    }

    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutAllDevices(@AuthenticationPrincipal Jwt jwt) {
        authService.logoutAllDevices(UUID.fromString(jwt.getSubject()));
    }

    @PutMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(UUID.fromString(jwt.getSubject()), request.currentPassword(), request.newPassword());
    }

    private static UUID sessionId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString(JwtVerification.SESSION_CLAIM));
    }
}
