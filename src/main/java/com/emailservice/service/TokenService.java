package com.emailservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
public class TokenService {

    private final RestTemplate restTemplate;
    private final String authUrl;
    private final String svcUsername;
    private final String svcPassword;

    private volatile String cachedToken;
    private volatile Instant tokenExpiry; // approximate expiry if your login response returns expiry

    public TokenService(RestTemplateBuilder builder,
                        @Value("${elibrary.auth.url}") String authUrl,
                        @Value("${elibrary.service.username}") String svcUsername,
                        @Value("${elibrary.service.password}") String svcPassword) {
        this.restTemplate = builder.build();
        this.authUrl = authUrl;
        this.svcUsername = svcUsername;
        this.svcPassword = svcPassword;
    }

    public synchronized String getToken() {
        if (cachedToken == null || tokenExpired()) {
            fetchToken();
        }
        return cachedToken;
    }

    private boolean tokenExpired() {
        return tokenExpiry == null || Instant.now().isAfter(tokenExpiry.minusSeconds(30));
    }

    private void fetchToken() {
        // adapt to your login DTO path and response structure
        Map<String,String> body = Map.of("username", svcUsername, "password", svcPassword);
        ResponseEntity<Map> resp = restTemplate.postForEntity(authUrl, body, Map.class);
        if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
            // try to grab token key name 'token' or 'accessToken' depending on your response
            String token = (String) resp.getBody().get("token");
            if (token == null) {
                token = (String) resp.getBody().get("accessToken");
            }
            if (token == null) {
                throw new IllegalStateException("Token not found in auth response: " + resp.getBody());
            }
            this.cachedToken = token;

            // If your response contains expiry (e.g. “expiresIn”), set tokenExpiry accordingly:
            Object expiresIn = resp.getBody().get("expiresIn"); // seconds
            if (expiresIn instanceof Number) {
                tokenExpiry = Instant.now().plusSeconds(((Number) expiresIn).longValue());
            } else {
                // fallback: set a default expiry (e.g. 50 minutes)
                tokenExpiry = Instant.now().plus(50, ChronoUnit.MINUTES);
            }
        } else {
            throw new RuntimeException("Unable to authenticate to elibrary: " + resp.getStatusCode());
        }
    }
}
