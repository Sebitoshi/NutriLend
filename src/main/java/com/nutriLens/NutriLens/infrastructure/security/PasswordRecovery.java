package com.nutriLens.NutriLens.infrastructure.security;

import com.nutriLens.NutriLens.application.exception.ServiceException;
import com.nutriLens.NutriLens.domain.model.AuthProviderType;
import com.nutriLens.NutriLens.domain.port.out.PasswordHasher;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.repository.JpaAuthProviderRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
public class PasswordRecovery {

    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REQUEST_COOLDOWN = Duration.ofMinutes(2);

    private final JpaAuthProviderRepository providers;
    private final PasswordHasher passwordHasher;
    private final PasswordResetDelivery delivery;
    private final TaskExecutor executor;
    private final TransactionTemplate transactions;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecovery(JpaAuthProviderRepository providers, PasswordHasher passwordHasher,
            PasswordResetDelivery delivery, @Qualifier("passwordRecoveryExecutor") TaskExecutor executor,
            TransactionTemplate transactions) {
        this.providers = providers;
        this.passwordHasher = passwordHasher;
        this.delivery = delivery;
        this.executor = executor;
        this.transactions = transactions;
    }

    public void requestLink(String email) {
        if (!delivery.isConfigured()) {
            throw new ServiceException("Recuperación de contraseña no disponible");
        }

        try {
            executor.execute(() -> sendLink(email));
        } catch (TaskRejectedException ex) {
            throw new ServiceException("Recuperación de contraseña temporalmente no disponible");
        }
    }

    private void sendLink(String email) {
        try {
            Link link = transactions.execute(status -> issueLink(email));
            if (link != null) {
                delivery.send(link.email(), link.token());
            }
        } catch (RuntimeException ex) {
            log.warn("No se pudo enviar el enlace de recuperación ({})", ex.getClass().getSimpleName());
        }
    }

    private Link issueLink(String email) {
        return providers.findFirstByProviderEmailAndAuthProviderTypeOrderByIdAsc(email, AuthProviderType.LOCAL)
                .filter(provider -> !provider.getUser().isDelete())
                .map(provider -> {
                    Instant now = Instant.now();
                    Instant lastRequest = provider.getPasswordResetRequestedAt();
                    if (lastRequest != null && lastRequest.plus(REQUEST_COOLDOWN).isAfter(now)) {
                        return null;
                    }

                    byte[] bytes = new byte[32];
                    random.nextBytes(bytes);
                    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                    provider.setPasswordResetHash(hashToken(token));
                    provider.setPasswordResetRequestedAt(now);
                    provider.setPasswordResetExpiresAt(now.plus(TOKEN_LIFETIME));
                    return new Link(provider.getProviderEmail(), token);
                })
                .orElse(null);
    }

    @Transactional
    public boolean resetPassword(String token, String password) {
        return providers.findByPasswordResetHashAndAuthProviderType(hashToken(token), AuthProviderType.LOCAL)
                .filter(provider -> !provider.getUser().isDelete())
                .filter(provider -> provider.getPasswordResetExpiresAt() != null
                        && provider.getPasswordResetExpiresAt().isAfter(Instant.now()))
                .map(provider -> {
                    provider.setPasswordHash(passwordHasher.hash(password));
                    provider.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
                    provider.setPasswordResetHash(null);
                    provider.setPasswordResetExpiresAt(null);
                    return true;
                })
                .orElse(false);
    }

    private String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no disponible", ex);
        }
    }

    private record Link(String email, String token) {
    }
}
