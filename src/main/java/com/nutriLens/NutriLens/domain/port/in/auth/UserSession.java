package com.nutriLens.NutriLens.domain.port.in.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class UserSession {
    private final Long userId;
    private final String email;
    private final Instant issuedAt;
}
