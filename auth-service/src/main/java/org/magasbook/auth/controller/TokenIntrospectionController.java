package org.magasbook.auth.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.magasbook.auth.security.JwtVerification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TokenIntrospectionController {
    private final JwtDecoder jwtDecoder;
    private final byte[] expectedAuthorization;

    TokenIntrospectionController(JwtDecoder jwtDecoder, @Value("${AUTH_INTROSPECTION_SECRET}") String secret) {
        this.jwtDecoder = jwtDecoder;
        if (!secret.matches("[A-Za-z0-9_-]{32,}")) {
            throw new IllegalArgumentException("AUTH_INTROSPECTION_SECRET must contain at least 32 URL-safe characters");
        }
        String credentials = Base64.getEncoder().encodeToString(("book-market:" + secret).getBytes(StandardCharsets.UTF_8));
        this.expectedAuthorization = ("Basic " + credentials).getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(value = "/internal/tokens/introspect", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    ResponseEntity<Map<String, Object>> introspect(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, defaultValue = "") String authorization,
            @RequestParam("token") @NotBlank @Size(max = 8192) String token) {
        if (!MessageDigest.isEqual(expectedAuthorization, authorization.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"token-introspection\"").build();
        }
        Map<String, Object> status;
        try {
            var jwt = jwtDecoder.decode(token);
            status = Map.of("active", true, "sub", jwt.getSubject(),
                    "role", jwt.getClaimAsString(JwtVerification.ROLE_CLAIM));
        } catch (JwtException | IllegalArgumentException e) {
            status = Map.of("active", false);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(status);
    }
}
