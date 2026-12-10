package com.example.url.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.inject.Singleton;

import java.util.concurrent.TimeUnit;

@Singleton
public class UrlMetrics {
    private final MeterRegistry registry;

    public UrlMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void httpRequest(String method, String route, int status, String outcome, long durationNanos) {
        Counter.builder("url_shortener_http_requests_total")
                .description("HTTP requests handled by the URL shortener")
                .tags("method", method, "route", route, "status", Integer.toString(status), "outcome", outcome)
                .register(registry)
                .increment();
        Timer.builder("url_shortener_http_request_duration_seconds")
                .description("HTTP request duration")
                .tags("method", method, "route", route, "status", Integer.toString(status), "outcome", outcome)
                .publishPercentiles(0.95, 0.99)
                .publishPercentileHistogram()
                .register(registry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
        if (status >= 400) {
            Counter.builder("url_shortener_http_errors_total")
                    .description("HTTP error responses")
                    .tags("method", method, "route", route, "status", Integer.toString(status), "outcome", outcome)
                    .register(registry)
                    .increment();
        }
    }

    public void redirect(String outcome) {
        Counter.builder("url_shortener_redirects_total")
                .description("Redirect lookup outcomes")
                .tag("outcome", outcome)
                .register(registry)
                .increment();
    }

    public void kafka(String operation, String topic, String outcome) {
        Counter.builder("url_shortener_kafka_messages_total")
                .description("Kafka message publish and consume outcomes")
                .tags("operation", operation, "topic", topic, "outcome", outcome)
                .register(registry)
                .increment();
    }
}
