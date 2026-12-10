package com.example.url.analytics;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ClickAnalyticsRepository {
    void save(ClickEvent event);
    long count(String code, Instant from, Instant to);
    List<DailyClicks> countByDay(String code, Instant from, Instant to);

    record DailyClicks(Instant day, long clicks) {
    }
}
