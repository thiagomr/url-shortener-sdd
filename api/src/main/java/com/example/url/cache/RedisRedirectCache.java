package com.example.url.cache;

import com.example.url.domain.UrlRecord;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.StringCodec;
import io.micronaut.context.annotation.Requires;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Singleton
@Requires(notEnv = "test")
public class RedisRedirectCache implements RedirectCache {
    private final StatefulRedisConnection<String, String> connection;

    public RedisRedirectCache(RedisClient client) {
        this.connection = client.connect(StringCodec.UTF8);
    }

    @Override
    public Optional<UrlRecord> get(String code) {
        String value;
        try {
            value = connection.sync().get(key(code));
        } catch (RuntimeException exception) {
            throw new CacheException("Unable to read redirect cache", exception);
        }
        if (value == null) {
            return Optional.empty();
        }
        var separator = value.indexOf('\n');
        if (separator < 0) {
            return Optional.empty();
        }
        var expiration = value.substring(0, separator);
        return Optional.of(new UrlRecord(
                code,
                value.substring(separator + 1),
                expiration.isEmpty() ? null : Instant.parse(expiration)));
    }

    @Override
    public void put(UrlRecord record, Duration ttl) {
        if (!ttl.isZero() && !ttl.isNegative()) {
            try {
                connection.sync().setex(key(record.code()), ttl.toSeconds(),
                        (record.expiresAt() == null ? "" : record.expiresAt().toString())
                                + "\n" + record.destination());
            } catch (RuntimeException exception) {
                throw new CacheException("Unable to write redirect cache", exception);
            }
        }
    }

    @PreDestroy
    void close() {
        connection.close();
    }

    private String key(String code) {
        return "redirect:" + code;
    }
}
