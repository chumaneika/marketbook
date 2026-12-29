package org.magasbook.auth.security;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.magasbook.auth.model.AuthAccount;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
public class AccessTokenIssuer {
    private static final Duration LIFETIME = Duration.ofMinutes(15);
    private static final JwsHeader HEADER = JwsHeader.with(SignatureAlgorithm.RS256).build();

    private final JwtEncoder jwtEncoder;

    public AccessTokenIssuer(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    public String issue(AuthAccount account, UUID sessionId, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtVerification.ISSUER)
                .audience(List.of(JwtVerification.AUDIENCE))
                .subject(account.getId().toString())
                .claim(JwtVerification.SESSION_CLAIM, sessionId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(LIFETIME))
                .id(UUID.randomUUID().toString())
                .claim(JwtVerification.TOKEN_USE_CLAIM, JwtVerification.ACCESS_TOKEN_USE)
                .claim(JwtVerification.ROLE_CLAIM, account.getRole())
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(HEADER, claims)).getTokenValue();
    }
}
