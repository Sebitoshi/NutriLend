package com.nutriLens.NutriLens.domain.port.in.auth;

public interface LoginWithGoogleUseCase {
    AuthResult loginWithGoogle(String idToken);
}
