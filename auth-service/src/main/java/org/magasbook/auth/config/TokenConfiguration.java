package org.magasbook.auth.config;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import org.magasbook.auth.security.JwtVerification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration(proxyBeanMethods = false)
class TokenConfiguration {
    @Bean
    JwtEncoder jwtEncoder(@Value(JwtVerification.PUBLIC_KEY_LOCATION) Resource publicKeyLocation,
            @Value("${JWT_PRIVATE_KEY_LOCATION:file:./.local/jwt-private.pem}") Resource privateKeyLocation)
            throws IOException {
        RSAPublicKey publicKey = JwtVerification.readPublicKey(publicKeyLocation);
        try (InputStream input = privateKeyLocation.getInputStream()) {
            RSAPrivateKey privateKey = RsaKeyConverters.pkcs8().convert(input);
            if (privateKey == null || !publicKey.getModulus().equals(privateKey.getModulus())) {
                throw new IllegalArgumentException("JWT signing key does not match the verification key");
            }
            return NimbusJwtEncoder.withKeyPair(publicKey, privateKey).build();
        }
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
