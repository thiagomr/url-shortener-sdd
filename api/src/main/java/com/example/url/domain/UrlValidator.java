package com.example.url.domain;

import jakarta.inject.Singleton;
import java.net.URI;
import java.time.Instant;

@Singleton
public class UrlValidator {
    public void validateDestination(String destination) {
        if (destination == null || destination.isBlank()) {
            throw new InvalidUrlException("destination is required");
        }
        try {
            var uri = URI.create(destination);
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null) {
                throw new InvalidUrlException("destination must be an HTTP or HTTPS URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new InvalidUrlException("destination must be a valid URL");
        }
    }

    public void validateExpiration(Instant expiresAt) {
        if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            throw new InvalidUrlException("expiration must be in the future");
        }
    }

    public void validateAlias(String alias) {
        if (alias != null && !CodeGenerator.isValid(alias)) {
            throw new InvalidUrlException("alias must be seven alphanumeric characters");
        }
    }
}
