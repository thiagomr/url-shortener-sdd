package com.example.url.analytics;

import jakarta.inject.Singleton;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;

@Singleton
public class ClickAnalyticsService {
    private static final Instant EARLIEST = Instant.parse("0001-01-01T00:00:00Z");
    private static final Instant LATEST = Instant.parse("9999-12-31T23:59:59.999999Z");
    private final ClickAnalyticsRepository repository;

    public ClickAnalyticsService(ClickAnalyticsRepository repository) {
        this.repository = repository;
    }

    public Aggregate aggregate(String code, String from, String to) {
        var fromDate = parseDate(from, "from");
        var toDate = parseDate(to, "to");
        if (fromDate.isPresent() && toDate.isPresent() && fromDate.get().isAfter(toDate.get())) {
            throw new InvalidAnalyticsQueryException("from must not be after to");
        }
        var start = fromDate.map(date -> date.atStartOfDay(ZoneOffset.UTC).toInstant())
                .orElse(EARLIEST);
        var end = toDate.map(date -> date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())
                .orElse(LATEST);
        return new Aggregate(code, repository.count(code, start, end),
                repository.countByDay(code, start, end));
    }

    private java.util.Optional<LocalDate> parseDate(String value, String name) {
        if (value == null || value.isBlank()) {
            return java.util.Optional.empty();
        }
        try {
            return java.util.Optional.of(LocalDate.parse(value));
        } catch (DateTimeParseException exception) {
            throw new InvalidAnalyticsQueryException(name + " must be an ISO-8601 UTC date");
        }
    }

    public record Aggregate(String code, long totalClicks, List<ClickAnalyticsRepository.DailyClicks> daily) {
    }
}
