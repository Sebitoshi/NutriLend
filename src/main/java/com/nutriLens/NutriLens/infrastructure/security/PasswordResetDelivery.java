package com.nutriLens.NutriLens.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

@Component
public class PasswordResetDelivery {

    private final URI endpoint;
    private final String secret;
    private final RestClient client;

    public PasswordResetDelivery(@Value("${password-reset.relay-url}") String url,
            @Value("${password-reset.relay-secret}") String secret) {
        endpoint = url.isBlank() ? null : URI.create(url);
        this.secret = secret;
        if (endpoint != null && (!"https".equals(endpoint.getScheme()) || endpoint.getHost() == null
                || endpoint.getUserInfo() != null || secret.length() < 32)) {
            throw new IllegalArgumentException("Configura un servicio de recuperación HTTPS y un secreto seguro");
        }
        var requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build());
        requests.setReadTimeout(Duration.ofSeconds(22));
        client = RestClient.builder().requestFactory(requests).build();
    }

    public boolean isConfigured() {
        return endpoint != null;
    }

    public void send(String email, String token) {
        client.post()
                .uri(endpoint)
                .headers(headers -> headers.setBearerAuth(secret))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email, "token", token))
                .retrieve()
                .toBodilessEntity();
    }
}
