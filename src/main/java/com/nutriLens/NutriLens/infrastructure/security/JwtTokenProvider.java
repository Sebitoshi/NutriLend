package com.nutriLens.NutriLens.infrastructure.security;

import com.nutriLens.NutriLens.domain.model.User;
import com.nutriLens.NutriLens.domain.port.out.TokenProvider;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider implements TokenProvider {

    static final String TOKEN_USE = "token_use";
    static final String ACCESS = "access";
    static final String ISSUED_AT_MS = "iat_ms";

    private final JwProperties properties;
    private final SecretKey jwtSigningKey;

    @Override
    public String generateAccessToken(User user) {
        return createToken(user, properties.getAccessTokenExpirationMs(), ACCESS);
    }

    @Override
    public String generateRefreshToken(User user) {
        return createToken(user, properties.getRefreshTokenExpirationMs(), "refresh");
    }

    private String createToken(User user, long expirationMs, String tokenUse) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .claim("id", user.getId())
                .claim(ISSUED_AT_MS, now.toEpochMilli())
                .claim("email", user.getEmail())
                .claim(TOKEN_USE, tokenUse)
                .signWith(jwtSigningKey, Jwts.SIG.HS512)
                .compact();
    }
}
