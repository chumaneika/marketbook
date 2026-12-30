package org.magasbook.gateway.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.ReactiveOpaqueTokenIntrospector;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {
    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity serverHttpSecurity,
            ReactiveOpaqueTokenIntrospector reactiveOpaqueTokenIntrospector) {
        return serverHttpSecurity
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .requestCache(ServerHttpSecurity.RequestCacheSpec::disable)
                .authorizeExchange(requests -> requests
                        .pathMatchers("/internal/**").denyAll()
                        .pathMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/liveness",
                                "/actuator/health/readiness", "/actuator/prometheus").permitAll()
                        .pathMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/webjars/swagger-ui/**",
                                "/v3/api-docs/swagger-config", "/openapi/*").permitAll()
                        .pathMatchers(HttpMethod.POST, "/auth/login", "/auth/register", "/auth/refresh",
                                "/auth/request-password-reset", "/auth/reset-password").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.opaqueToken(opaque -> opaque
                        .introspector(token -> reactiveOpaqueTokenIntrospector.introspect(token).map(principal ->
                                new DefaultOAuth2AuthenticatedPrincipal(principal.getName(), principal.getAttributes(),
                                        List.of(new SimpleGrantedAuthority("ROLE_" + principal.getAttribute("role"))))))))
                .build();
    }
}
