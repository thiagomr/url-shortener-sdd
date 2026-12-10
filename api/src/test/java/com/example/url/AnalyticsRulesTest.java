package com.example.url;

import com.example.url.analytics.ClickAnalyticsRepository;
import com.example.url.analytics.ClickAnalyticsService;
import com.example.url.analytics.InvalidAnalyticsQueryException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsRulesTest {
    @Test
    void aggregatesUsingInclusiveUtcDateBounds() {
        var repository = new RecordingRepository();
        var service = new ClickAnalyticsService(repository);

        var result = service.aggregate("abc1234", "2026-01-01", "2026-01-02");

        assertEquals("abc1234", result.code());
        assertEquals(2, result.totalClicks());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), repository.from);
        assertEquals(Instant.parse("2026-01-03T00:00:00Z"), repository.to);
        assertEquals(2, result.daily().size());
    }

    @Test
    void rejectsMalformedAndReversedDateRanges() {
        var service = new ClickAnalyticsService(new RecordingRepository());

        assertThrows(InvalidAnalyticsQueryException.class,
                () -> service.aggregate("abc1234", "not-a-date", null));
        assertThrows(InvalidAnalyticsQueryException.class,
                () -> service.aggregate("abc1234", "2026-01-03", "2026-01-02"));
    }

    private static final class RecordingRepository implements ClickAnalyticsRepository {
        private Instant from;
        private Instant to;

        @Override
        public void save(com.example.url.analytics.ClickEvent event) {
        }

        @Override
        public long count(String code, Instant from, Instant to) {
            this.from = from;
            this.to = to;
            return 2;
        }

        @Override
        public List<DailyClicks> countByDay(String code, Instant from, Instant to) {
            return List.of(
                    new DailyClicks(Instant.parse("2026-01-01T00:00:00Z"), 1),
                    new DailyClicks(Instant.parse("2026-01-02T00:00:00Z"), 1));
        }
    }
}
