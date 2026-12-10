package com.example.url.domain;

import java.time.Instant;

public record UrlRecord(String code, String destination, Instant expiresAt) {
    public boolean isActiveAt(Instant now) {
        return expiresAt == null || now.isBefore(expiresAt);
    }
}
