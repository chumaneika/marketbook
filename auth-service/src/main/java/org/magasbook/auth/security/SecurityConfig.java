package org.magasbook.auth.security;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.DispatcherType;
import org.magasbook.auth.service.persistence.AuthPersistenceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {
    @Bean
    JwtDecoder jwtDecoder(@Value(JwtVerification.PUBLIC_KEY_LOCATION) Resource publicKey,
            AuthPersistenceService authPersistenceService) throws IOException {
        var decoder = NimbusJwtDecoder.withPublicKey(JwtVerification.readPublicKey(publicKey)).build();
        decoder.setJwtValidator(JwtVerification.accessTokenValidator());
        // The same decoder protects auth endpoints and the internal introspection endpoint.
        return token -> {
            var jwt = decoder.decode(token);
            String sessionId = jwt.getClaimAsString(JwtVerification.SESSION_CLAIM);
            try {
                if (sessionId != null && authPersistenceService.isSessionActive(UUID.fromString(sessionId),
                        UUID.fromString(jwt.getSubject()), jwt.getClaimAsString(JwtVerification.ROLE_CLAIM))) {
                    return jwt;
                }
            } catch (IllegalArgumentException exception) {
                throw new BadJwtException("Invalid session identifier", exception);
            }
            throw new BadJwtException("Session is no longer active");
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/liveness",
                                "/actuator/health/readiness", "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v3/api-docs").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/register", "/auth/refresh",
                                "/auth/request-password-reset", "/auth/reset-password",
                                "/internal/tokens/introspect").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(JwtVerification.authenticationConverter())))
                .build();
    }
}
