package com.nutriLens.NutriLens.domain.port.out;

import com.nutriLens.NutriLens.domain.model.AuthProvider;
import com.nutriLens.NutriLens.domain.model.AuthProviderType;

import java.time.Instant;
import java.util.Optional;

public interface AuthProviderRepository {
    Optional<AuthProvider> findByProviderEmailAndType(String email, AuthProviderType type);
    Optional<AuthProvider> findByProviderUserIdAndType(String providerUserId, AuthProviderType type);
    AuthProvider save(AuthProvider authProvider);
    boolean passwordChangedSince(Long userId, Instant issuedAt);
}
