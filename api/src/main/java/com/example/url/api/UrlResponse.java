package com.example.url.api;

import com.example.url.domain.UrlRecord;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record UrlResponse(String code, String destination, java.time.Instant expiresAt) {
    public static UrlResponse from(UrlRecord record) {
        return new UrlResponse(record.code(), record.destination(), record.expiresAt());
    }
}
