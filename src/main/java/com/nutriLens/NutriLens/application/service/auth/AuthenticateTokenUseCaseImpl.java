package com.nutriLens.NutriLens.application.service.auth;

import com.nutriLens.NutriLens.application.exception.InvalidCredential;
import com.nutriLens.NutriLens.domain.port.in.auth.AuthenticateTokenUseCase;
import com.nutriLens.NutriLens.domain.port.in.auth.UserSession;
import com.nutriLens.NutriLens.domain.port.out.AuthProviderRepository;
import com.nutriLens.NutriLens.domain.port.out.TokenValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticateTokenUseCaseImpl implements AuthenticateTokenUseCase {

    private final TokenValidator tokenValidator;

    private final AuthProviderRepository authProviders;

    @Override
    public UserSession execute(String token) {
        return tokenValidator.validateAccessToken(token)
                .filter(session -> !authProviders.passwordChangedSince(session.getUserId(), session.getIssuedAt()))
                .orElseThrow(() -> new InvalidCredential("Token inválido"));
    }
}
