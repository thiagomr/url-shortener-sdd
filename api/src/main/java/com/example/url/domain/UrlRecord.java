package com.example.url.domain;

import java.time.Instant;

public record UrlRecord(String code, String destination, String name, Instant createdAt, Instant expiresAt) {
    public UrlRecord(String code, String destination, Instant expiresAt) {
        this(code, destination, null, Instant.now(), expiresAt);
    }

    public UrlRecord(String code, String destination, String name, Instant expiresAt) {
        this(code, destination, name, Instant.now(), expiresAt);
    }

    public boolean isActiveAt(Instant now) {
        return expiresAt == null || now.isBefore(expiresAt);
    }
}
