package com.nutriLens.NutriLens.infrastructure.port.out.persistence.repository;

import com.nutriLens.NutriLens.infrastructure.port.out.persistence.entity.AuthProviderEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;

import com.nutriLens.NutriLens.domain.model.AuthProviderType;
import java.util.Optional;

public interface JpaAuthProviderRepository extends JpaRepository<AuthProviderEntity, Long> {
    Optional<AuthProviderEntity> findByProviderUserIdAndAuthProviderType(String providerUserId,
            AuthProviderType authProviderType);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<AuthProviderEntity> findByProviderEmailAndAuthProviderType(String providerEmail, AuthProviderType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthProviderEntity> findFirstByProviderEmailAndAuthProviderTypeOrderByIdAsc(String email, AuthProviderType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthProviderEntity> findByPasswordResetHashAndAuthProviderType(String hash, AuthProviderType type);

    boolean existsByUserIdAndPasswordChangedAtGreaterThanEqual(Long userId, Instant issuedAt);
}
