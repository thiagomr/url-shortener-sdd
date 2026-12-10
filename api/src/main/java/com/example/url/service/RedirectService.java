package com.example.url.service;

import com.example.url.cache.RedirectCache;
import com.example.url.cache.CacheException;
import com.example.url.domain.UrlRecord;
import com.example.url.persistence.UrlRepository;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.time.Instant;

@Singleton
public class RedirectService {
    private final UrlRepository repository;
    private final RedirectCache cache;

    public RedirectService(UrlRepository repository, RedirectCache cache) {
        this.repository = repository;
        this.cache = cache;
    }

    public UrlRecord findActive(String code, Instant now) {
        try {
            var cached = cache.get(code);
            if (cached.isPresent()) {
                var record = cached.get();
                return record.isActiveAt(now) ? record : null;
            }
        } catch (CacheException ignored) {
            // A cache outage must not prevent the database fallback.
        }
        var record = repository.findByCode(code).orElse(null);
        if (record == null || !record.isActiveAt(now)) {
            return null;
        }
        try {
            var ttl = record.expiresAt() == null
                    ? Duration.ofHours(24)
                    : Duration.between(now, record.expiresAt());
            cache.put(record, ttl);
        } catch (CacheException ignored) {
            // A cache outage does not change the successful database result.
        }
        return record;
    }
}
