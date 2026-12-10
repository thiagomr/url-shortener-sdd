package com.example.url.cache;

import com.example.url.domain.UrlRecord;
import java.time.Duration;
import java.util.Optional;

public interface RedirectCache {
    Optional<UrlRecord> get(String code);
    void put(UrlRecord record, Duration ttl);
}
