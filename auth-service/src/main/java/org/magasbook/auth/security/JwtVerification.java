package org.magasbook.auth.security;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

public final class JwtVerification {
    public static final String PUBLIC_KEY_LOCATION = "${JWT_PUBLIC_KEY_LOCATION:file:./.local/jwt-public.pem}";
    public static final String ISSUER = "book-market-auth";
    public static final String AUDIENCE = "book-market-api";
    public static final String ROLE_CLAIM = "role";
    public static final String SESSION_CLAIM = "sid";
    public static final String TOKEN_USE_CLAIM = "token_use";
    public static final String ACCESS_TOKEN_USE = "access";
    private static final Set<String> ROLES = Set.of("GUEST", "AUTHENTICATED", "ADMIN", "SENIOR_ADMIN");

    private JwtVerification() {
    }

    public static RSAPublicKey readPublicKey(Resource resource) throws IOException {
        try (InputStream input = resource.getInputStream()) {
            RSAPublicKey key = RsaKeyConverters.x509().convert(input);
            if (key == null || key.getModulus().bitLength() < 2048) {
                throw new IllegalArgumentException("JWT verification requires an RSA public key of at least 2048 bits");
            }
            return key;
        }
    }

    public static OAuth2TokenValidator<Jwt> accessTokenValidator() {
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(ISSUER),
                new JwtClaimValidator<List<String>>("aud", audience -> audience != null && audience.contains(AUDIENCE)),
                new JwtClaimValidator<>("exp", expiration -> expiration != null),
                new JwtClaimValidator<>("sub", subject -> subject instanceof String value && !value.isBlank()),
                new JwtClaimValidator<>(TOKEN_USE_CLAIM, ACCESS_TOKEN_USE::equals),
                new JwtClaimValidator<>(ROLE_CLAIM, role -> role instanceof String value && ROLES.contains(value)));
    }

    public static JwtAuthenticationConverter authenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(ROLE_CLAIM);
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
