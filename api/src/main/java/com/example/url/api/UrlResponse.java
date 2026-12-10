package com.example.url.api;

import com.example.url.domain.UrlRecord;
import io.micronaut.serde.annotation.Serdeable;
import java.net.URI;

@Serdeable
public record UrlResponse(String code, String shortUrl, String destination, String name,
                          java.time.Instant createdAt, java.time.Instant expiresAt) {
    public static UrlResponse from(UrlRecord record, String backendHost) {
        var shortUrl = URI.create("http://" + backendHost + "/" + record.code()).toString();
        return new UrlResponse(record.code(), shortUrl, record.destination(), record.name(),
                record.createdAt(), record.expiresAt());
    }
}
