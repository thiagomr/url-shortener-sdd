package com.example.url.api;

import io.micronaut.serde.annotation.Serdeable;
import java.time.Instant;

@Serdeable
public record CreateUrlRequest(String destination, Instant expiresAt, String alias, String name) {
    public CreateUrlRequest(String destination, Instant expiresAt, String alias) {
        this(destination, expiresAt, alias, null);
    }
}
