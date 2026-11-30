package com.nutriLens.NutriLens.infrastructure.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.nutriLens.NutriLens.application.exception.InvalidCredential;
import com.nutriLens.NutriLens.application.exception.ServiceException;
import com.nutriLens.NutriLens.domain.port.out.GoogleIdentityVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

@Component
public class GoogleIdTokenValidator implements GoogleIdentityVerifier {

    private final GoogleIdTokenVerifier verifier;

    public GoogleIdTokenValidator(@Value("${auth.google.client-id:}") String clientId) {
        verifier = clientId.isBlank() ? null : new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(List.of(clientId.strip()))
                .build();
    }

    @Override
    public Identity verify(String idToken) {
        if (verifier == null) {
            throw new ServiceException("Inicio de sesión con Google no disponible");
        }

        GoogleIdToken token;
        try {
            token = GoogleIdToken.parse(GsonFactory.getDefaultInstance(), idToken);
        } catch (IOException | IllegalArgumentException ex) {
            throw new InvalidCredential("Credenciales de Google inválidas");
        }

        GoogleIdToken.Payload payload = token.getPayload();
        if (payload.getExpirationTimeSeconds() == null || payload.getIssuedAtTimeSeconds() == null
                || payload.getSubject() == null || payload.getSubject().isBlank()
                || payload.getEmail() == null || payload.getEmail().isBlank()
                || !Boolean.TRUE.equals(payload.getEmailVerified())) {
            throw new InvalidCredential("Credenciales de Google inválidas");
        }

        try {
            if (!verifier.verify(token)) {
                throw new InvalidCredential("Credenciales de Google inválidas");
            }
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new InvalidCredential("Credenciales de Google inválidas");
        } catch (IOException ex) {
            throw new ServiceException("No se pudo verificar la identidad con Google");
        }

        return new Identity(payload.getSubject(), payload.getEmail(),
                (String) payload.get("name"), (String) payload.get("picture"));
    }
}
