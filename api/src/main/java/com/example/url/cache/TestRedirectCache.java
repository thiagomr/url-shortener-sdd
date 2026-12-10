package com.example.url.cache;

import com.example.url.domain.UrlRecord;
import io.micronaut.context.annotation.Requires;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@Requires(env = "test")
public class TestRedirectCache implements RedirectCache {
    private final Map<String, UrlRecord> records = new ConcurrentHashMap<>();

    public Optional<UrlRecord> get(String code) {
        return Optional.ofNullable(records.get(code));
    }

    public void put(UrlRecord record, Duration ttl) {
        records.put(record.code(), record);
    }
}
