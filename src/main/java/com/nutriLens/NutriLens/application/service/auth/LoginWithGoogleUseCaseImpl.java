package com.nutriLens.NutriLens.application.service.auth;

import com.nutriLens.NutriLens.application.exception.Alredyexisting;
import com.nutriLens.NutriLens.application.exception.InvalidCredential;
import com.nutriLens.NutriLens.domain.port.out.GoogleIdentityVerifier;
import com.nutriLens.NutriLens.domain.model.AuthProvider;
import com.nutriLens.NutriLens.domain.model.AuthProviderType;
import com.nutriLens.NutriLens.domain.model.User;
import com.nutriLens.NutriLens.domain.port.in.auth.AuthResult;
import com.nutriLens.NutriLens.domain.port.in.auth.LoginWithGoogleUseCase;
import com.nutriLens.NutriLens.domain.port.out.AuthProviderRepository;
import com.nutriLens.NutriLens.domain.port.out.TokenProvider;
import com.nutriLens.NutriLens.domain.port.out.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginWithGoogleUseCaseImpl implements LoginWithGoogleUseCase {

    private final AuthProviderRepository authProviderRepository;
    private final UserRepository userRepository;
    private final TokenProvider tokenProvider;

    private final GoogleIdentityVerifier googleIdentityVerifier;

    @Override
    @Transactional
    public AuthResult loginWithGoogle(String idToken) {
        GoogleIdentityVerifier.Identity identity = googleIdentityVerifier.verify(idToken);

        AuthProvider authProvider = authProviderRepository
                .findByProviderUserIdAndType(identity.subject(), AuthProviderType.GOOGLE)
                .orElseGet(() -> {
                    if (userRepository.findByEmail(identity.email()).isPresent()) {
                        throw new Alredyexisting("Este usuario ya está registrado");
                    }

                    User user = new User();
                    user.setEmail(identity.email());
                    user.setDisplayName(identity.name());
                    User savedUser = userRepository.save(user);

                    AuthProvider newProvider = new AuthProvider(savedUser, AuthProviderType.GOOGLE, identity.subject());
                    newProvider.setProviderEmail(identity.email());
                    newProvider.setProviderAvatarUrl(identity.avatarUrl());
                    return authProviderRepository.save(newProvider);
                });

        User user = authProvider.getUser();

        if (user.isDelete()) {
            throw new InvalidCredential("Usuario deshabilitado");
        }

        String accessToken = tokenProvider.generateAccessToken(user);
        String refreshToken = tokenProvider.generateRefreshToken(user);

        return new AuthResult(accessToken, refreshToken);
    }
}
