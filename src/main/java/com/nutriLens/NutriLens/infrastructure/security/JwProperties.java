package com.nutriLens.NutriLens.infrastructure.security;

import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Setter
@Configuration(proxyBeanMethods = false)
@ConfigurationProperties(prefix = "jwt")
public class JwProperties {

    private String secret;
    @Getter
    private long accessTokenExpirationMs;
    @Getter
    private long refreshTokenExpirationMs;

    @Bean
    SecretKey jwtSigningKey() {
        if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 64) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 64 bytes");
        }
        if (accessTokenExpirationMs <= 0 || refreshTokenExpirationMs <= 0) {
            throw new IllegalStateException("Las duraciones de los JWT deben ser positivas");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
