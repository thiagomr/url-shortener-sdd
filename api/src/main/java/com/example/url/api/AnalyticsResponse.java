package com.example.url.api;

import com.example.url.analytics.ClickAnalyticsService;
import io.micronaut.serde.annotation.Serdeable;
import java.time.Instant;
import java.util.List;

@Serdeable
public record AnalyticsResponse(String code, long totalClicks, List<DailyBucket> daily) {
    public static AnalyticsResponse from(ClickAnalyticsService.Aggregate aggregate) {
        return new AnalyticsResponse(aggregate.code(), aggregate.totalClicks(),
                aggregate.daily().stream().map(day -> new DailyBucket(day.day(), day.clicks())).toList());
    }

    @Serdeable
    public record DailyBucket(Instant day, long clicks) {
    }
}
