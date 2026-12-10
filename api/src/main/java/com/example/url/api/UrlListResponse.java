package com.example.url.api;

import com.example.url.persistence.UrlRepository;
import io.micronaut.serde.annotation.Serdeable;
import java.time.Instant;
import java.util.List;

@Serdeable
public record UrlListResponse(List<Item> items, long total) {
    @Serdeable
    public record Item(String code, String shortUrl, String destination, String name,
                       Instant createdAt, Instant expiresAt, long clicks) {
        static Item from(UrlRepository.RecentUrl recent, String baseUrl) {
            var record = recent.record();
            return new Item(record.code(), baseUrl + "/" + record.code(), record.destination(),
                    record.name(), record.createdAt(), record.expiresAt(), recent.clicks());
        }
    }
}
