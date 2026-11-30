package com.nutriLens.NutriLens;

import com.nutriLens.NutriLens.application.exception.InvalidCredential;
import com.nutriLens.NutriLens.domain.model.ActivityLevel;
import com.nutriLens.NutriLens.domain.model.Goal;
import com.nutriLens.NutriLens.domain.model.Preference;
import com.nutriLens.NutriLens.domain.port.in.auth.AuthenticateTokenUseCase;
import com.nutriLens.NutriLens.domain.port.in.auth.LoginUserUseCase;
import com.nutriLens.NutriLens.domain.port.in.auth.RegisterUserUseCase;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.repository.JpaAuthProviderRepository;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.repository.JpaUserRepository;
import com.nutriLens.NutriLens.infrastructure.security.PasswordRecovery;
import com.nutriLens.NutriLens.infrastructure.security.PasswordResetDelivery;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
class PasswordRecoveryTests {

    @Autowired
    private PasswordRecovery recovery;

    @Autowired
    private RegisterUserUseCase registration;

    @Autowired
    private LoginUserUseCase login;

    @Autowired
    private AuthenticateTokenUseCase authentication;

    @Autowired
    private JpaAuthProviderRepository providers;

    @Autowired
    private JpaUserRepository users;

    @Autowired
    private TransactionTemplate transactions;

    @MockitoBean
    private PasswordResetDelivery delivery;

    @Test
    void changesPasswordOnceAndRevokesThePreviousSession() {
        when(delivery.isConfigured()).thenReturn(true);
        String email = UUID.randomUUID() + "@example.invalid";
        String originalPassword = "original-password-42";
        String newPassword = "new-password-387";
        var originalTokens = registration.register("Recovery test", email, originalPassword,
                64f, 170f, 30, Preference.NORMAL, 3, Goal.MAINTAIN_WEIGHT, ActivityLevel.MEDIUM);
        long userId = authentication.execute(originalTokens.getAccessToken()).getUserId();
        try {
            recovery.requestLink(email);
            var deliveredToken = ArgumentCaptor.forClass(String.class);
            verify(delivery, timeout(8000)).send(eq(email), deliveredToken.capture());

            String token = deliveredToken.getValue();
            assertThat(token).matches("[A-Za-z0-9_-]{43}");
            assertThat(recovery.resetPassword(token, newPassword)).isTrue();
            assertThat(recovery.resetPassword(token, originalPassword)).isFalse();
            assertThatThrownBy(() -> authentication.execute(originalTokens.getAccessToken()))
                    .isInstanceOf(InvalidCredential.class);
            assertThatThrownBy(() -> login.login(email, originalPassword)).isInstanceOf(InvalidCredential.class);
            String current = login.login(email, newPassword).getAccessToken();
            assertThat(authentication.execute(current).getUserId()).isEqualTo(userId);
        } finally {
            transactions.executeWithoutResult(status -> {
                providers.findFirstByProviderEmailAndAuthProviderTypeOrderByIdAsc(email,
                                com.nutriLens.NutriLens.domain.model.AuthProviderType.LOCAL)
                        .ifPresent(providers::delete);
                users.deleteById(userId);
            });
        }
    }
}
