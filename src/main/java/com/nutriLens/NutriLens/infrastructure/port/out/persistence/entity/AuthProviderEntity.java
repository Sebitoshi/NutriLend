package com.nutriLens.NutriLens.infrastructure.port.out.persistence.entity;

import com.nutriLens.NutriLens.domain.model.AuthProviderType;
import jakarta.persistence.*;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "auth_providers", indexes = @Index(name = "idx_password_reset_hash", columnList = "password_reset_hash"))
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthProviderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    private AuthProviderType authProviderType;

    private String providerUserId;
    private String providerEmail;
    private String providerAvatarUrl;
    private String passwordHash;

    @Column(name = "password_reset_hash", length = 64)
    private String passwordResetHash;
    private Instant passwordResetExpiresAt;
    private Instant passwordResetRequestedAt;
    private Instant passwordChangedAt;
}
