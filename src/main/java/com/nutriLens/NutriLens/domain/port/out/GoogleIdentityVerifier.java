package com.nutriLens.NutriLens.domain.port.out;

public interface GoogleIdentityVerifier {

    Identity verify(String idToken);

    record Identity(String subject, String email, String name, String avatarUrl) {
    }
}
