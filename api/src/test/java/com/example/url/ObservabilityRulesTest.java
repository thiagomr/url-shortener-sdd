package com.example.url;

import com.example.url.observability.UrlMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObservabilityRulesTest {
    @Test
    void recordsBoundedHttpRedirectAndKafkaSeries() {
        var registry = new SimpleMeterRegistry();
        var metrics = new UrlMetrics(registry);

        metrics.httpRequest("GET", "/{code}", 302, "success", 1_000_000);
        metrics.httpRequest("GET", "/{code}", 404, "error", 2_000_000);
        metrics.redirect("success");
        metrics.kafka("publish", "url-clicks", "success");
        metrics.kafka("consume", "url-clicks", "failure");

        assertEquals(1.0, registry.get("url_shortener_http_requests_total")
                .tag("route", "/{code}").tag("status", "302").counter().count());
        assertEquals(1.0, registry.get("url_shortener_http_errors_total")
                .tag("route", "/{code}").tag("status", "404").counter().count());
        assertEquals(1.0, registry.get("url_shortener_http_request_duration_seconds")
                .tag("route", "/{code}").tag("status", "302").timer().count());
        assertEquals(1.0, registry.get("url_shortener_http_request_duration_seconds")
                .tag("route", "/{code}").tag("status", "404").timer().count());
        assertEquals(1.0, registry.get("url_shortener_redirects_total")
                .tag("outcome", "success").counter().count());
        assertEquals(1.0, registry.get("url_shortener_kafka_messages_total")
                .tag("operation", "publish").counter().count());
        assertTrue(registry.getMeters().stream().allMatch(meter -> meter.getId().getTags().stream()
                .noneMatch(tag -> tag.getValue().length() > 32)));
    }
}
