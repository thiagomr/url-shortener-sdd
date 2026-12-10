package com.example.url;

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
}
