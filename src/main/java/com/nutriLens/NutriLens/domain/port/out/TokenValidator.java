package com.nutriLens.NutriLens.domain.port.out;

import com.nutriLens.NutriLens.domain.port.in.auth.UserSession;

import java.util.Optional;

public interface TokenValidator {
    Optional<UserSession> validateAccessToken(String token);
}
