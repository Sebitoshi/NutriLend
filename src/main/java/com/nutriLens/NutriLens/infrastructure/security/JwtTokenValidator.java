package com.nutriLens.NutriLens.infrastructure.security;

import com.nutriLens.NutriLens.domain.port.in.auth.UserSession;
import com.nutriLens.NutriLens.domain.port.out.TokenValidator;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Component
public class JwtTokenValidator implements TokenValidator {

    private final JwtParser parser;

    public JwtTokenValidator(SecretKey jwtSigningKey) {
        parser = Jwts.parser()
                .verifyWith(jwtSigningKey)
                .sig().clear().add(Jwts.SIG.HS512).and()
                .require(JwtTokenProvider.TOKEN_USE, JwtTokenProvider.ACCESS)
                .build();
    }

    @Override
    public Optional<UserSession> validateAccessToken(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            Long userId = claims.get("id", Long.class);
            String email = claims.getSubject();
            Date issuedAt = claims.getIssuedAt();
            if (userId == null || userId <= 0 || email == null || email.isBlank() || issuedAt == null || claims.getExpiration() == null) {
                return Optional.empty();
            }
            Long issuedAtMs = claims.get(JwtTokenProvider.ISSUED_AT_MS, Long.class);
            Instant issued = issuedAtMs == null ? issuedAt.toInstant() : Instant.ofEpochMilli(issuedAtMs);
            return Optional.of(new UserSession(userId, email, issued));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
