package com.example.url.service;

import com.example.url.cache.RedirectCache;
import com.example.url.cache.CacheException;
import com.example.url.analytics.ClickEvent;
import com.example.url.analytics.ClickEventPublisher;
import com.example.url.domain.UrlRecord;
import com.example.url.persistence.UrlRepository;
import com.example.url.observability.UrlMetrics;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Singleton
public class RedirectService {
    private final UrlRepository repository;
    private final RedirectCache cache;
    private final ClickEventPublisher publisher;
    private static final Logger LOG = LoggerFactory.getLogger(RedirectService.class);
    private final UrlMetrics metrics;

    public RedirectService(UrlRepository repository, RedirectCache cache, ClickEventPublisher publisher) {
        this(repository, cache, publisher, new UrlMetrics(new io.micrometer.core.instrument.simple.SimpleMeterRegistry()));
    }

    @Inject
    public RedirectService(UrlRepository repository, RedirectCache cache, ClickEventPublisher publisher,
                           UrlMetrics metrics) {
        this.repository = repository;
        this.cache = cache;
        this.publisher = publisher;
        this.metrics = metrics;
    }

    public RedirectService(UrlRepository repository, RedirectCache cache) {
        this(repository, cache, event -> {
        });
    }

    public UrlRecord findActive(String code, Instant now) {
        try {
            var cached = cache.get(code);
            if (cached.isPresent()) {
                var record = cached.get();
                if (!record.isActiveAt(now)) {
                    metrics.redirect("expired");
                    return null;
                }
                publish(record, now);
                metrics.redirect("success");
                return record;
            }
        } catch (CacheException ignored) {
            // A cache outage must not prevent the database fallback.
        }
        var record = repository.findByCode(code).orElse(null);
        if (record == null || !record.isActiveAt(now)) {
            metrics.redirect(record == null ? "not_found" : "expired");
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
        publish(record, now);
        metrics.redirect("success");
        return record;
    }

    private void publish(UrlRecord record, Instant occurredAt) {
        try {
            publisher.publish(new ClickEvent(UUID.randomUUID(), record.code(), occurredAt));
        } catch (RuntimeException exception) {
            LOG.warn("Unable to publish click event for codeHash={}", hashCode(record.code()), exception);
        }
    }

    private String hashCode(String code) {
        return Integer.toHexString(code.hashCode());
    }
}
