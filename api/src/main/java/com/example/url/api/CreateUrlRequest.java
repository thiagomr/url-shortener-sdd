package com.example.url.api;

import io.micronaut.serde.annotation.Serdeable;
import java.time.Instant;

@Serdeable
public record CreateUrlRequest(String destination, Instant expiresAt, String alias) {
}
