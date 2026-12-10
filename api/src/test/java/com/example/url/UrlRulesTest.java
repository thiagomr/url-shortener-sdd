package com.example.url;

import com.example.url.analytics.ClickEvent;
import com.example.url.analytics.ClickEventPublisher;
import com.example.url.domain.CodeGenerator;
import com.example.url.domain.InvalidUrlException;
import com.example.url.domain.UrlRecord;
import com.example.url.domain.UrlValidator;
import com.example.url.persistence.DuplicateCodeException;
import com.example.url.persistence.UrlRepository;
import com.example.url.service.CodeGenerationException;
import com.example.url.service.RedirectService;
import com.example.url.service.UrlService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class UrlRulesTest {
    @Test
    void generatedCodesHaveSevenAlphanumericCharacters() {
        var generator = new CodeGenerator();
        for (int i = 0; i < 100; i++) {
            assertTrue(CodeGenerator.isValid(generator.generate()));
        }
    }

    @Test
    void validatorRejectsNonHttpDestinationsAndPastExpiration() {
        var validator = new UrlValidator();
        assertThrows(InvalidUrlException.class, () -> validator.validateDestination("ftp://example.com"));
        assertThrows(InvalidUrlException.class, () -> validator.validateExpiration(Instant.now().minusSeconds(1)));
        assertDoesNotThrow(() -> validator.validateDestination("https://example.com/path"));
    }

    @Test
    void generatedCodeRetriesCollisionsAndEventuallyFails() {
        var repository = new InMemoryRepository();
        repository.alwaysCollide = true;
        var service = new UrlService(repository, new CodeGenerator(), new UrlValidator());
        assertThrows(CodeGenerationException.class,
                () -> service.create("https://example.com", null, null));
        assertEquals(5, repository.attempts);
    }

    @Test
    void redirectChecksExpirationOnCachedRecords() {
        var repository = new InMemoryRepository();
        var cache = new FakeCache();
        var service = new RedirectService(repository, cache);
        var expired = new UrlRecord("abc1234", "https://example.com", Instant.now().minusSeconds(1));
        cache.record = expired;
        assertNull(service.findActive(expired.code(), Instant.now()));
    }

    @Test
    void activeRedirectPublishesOnlyTheMinimalClickEvent() {
        var repository = new InMemoryRepository();
        var publisher = new RecordingPublisher();
        var record = new UrlRecord("abc1234", "https://example.com", null);
        repository.save(record);

        assertSame(record, new RedirectService(repository, new FakeCache(), publisher)
                .findActive(record.code(), Instant.parse("2026-01-01T00:00:00Z")));
        assertEquals(1, publisher.events.size());
        var event = publisher.events.getFirst();
        assertEquals(record.code(), event.code());
        assertNotNull(event.eventId());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), event.occurredAt());
    }

    @Test
    void missingAndExpiredRedirectsDoNotPublish() {
        var repository = new InMemoryRepository();
        var publisher = new RecordingPublisher();
        var expired = new UrlRecord("abc1234", "https://example.com",
                Instant.parse("2025-01-01T00:00:00Z"));
        repository.save(expired);
        var service = new RedirectService(repository, new FakeCache(), publisher);

        assertNull(service.findActive("missing", Instant.now()));
        assertNull(service.findActive(expired.code(), Instant.parse("2026-01-01T00:00:00Z")));
        assertTrue(publisher.events.isEmpty());
    }

    @Test
    void publisherFailureDoesNotChangeSuccessfulRedirect() {
        var repository = new InMemoryRepository();
        var record = new UrlRecord("abc1234", "https://example.com", null);
        repository.save(record);
        var publisher = (ClickEventPublisher) event -> {
            throw new IllegalStateException("broker unavailable");
        };

        assertSame(record, new RedirectService(repository, new FakeCache(), publisher)
                .findActive(record.code(), Instant.now()));
    }

    private static final class InMemoryRepository implements UrlRepository {
        private final Map<String, UrlRecord> records = new HashMap<>();
        private boolean alwaysCollide;
        private int attempts;

        public UrlRecord save(UrlRecord record) {
            attempts++;
            if (alwaysCollide) {
                throw new DuplicateCodeException(record.code());
            }
            if (records.putIfAbsent(record.code(), record) != null) {
                throw new DuplicateCodeException(record.code());
            }
            return record;
        }

        public Optional<UrlRecord> findByCode(String code) {
            return Optional.ofNullable(records.get(code));
        }
    }

    private static final class FakeCache implements com.example.url.cache.RedirectCache {
        private UrlRecord record;

        public Optional<UrlRecord> get(String code) {
            return Optional.ofNullable(record);
        }

        public void put(UrlRecord value, java.time.Duration ttl) {
            record = value;
        }
    }

    private static final class RecordingPublisher implements ClickEventPublisher {
        private final java.util.List<ClickEvent> events = new java.util.ArrayList<>();

        public void publish(ClickEvent event) {
            events.add(event);
        }
    }
}
