package com.example;

import com.example.url.api.CreateUrlRequest;
import com.example.url.api.UrlResponse;
import com.example.url.api.AnalyticsResponse;
import com.example.url.api.UrlListResponse;
import com.example.url.analytics.ClickAnalyticsRepository;
import com.example.url.analytics.ClickEvent;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.runtime.EmbeddedApplication;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

import jakarta.inject.Inject;
import java.time.Instant;
import java.util.UUID;

@MicronautTest
class UrlshortenerTest {

    @Inject
    EmbeddedApplication<?> application;

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    ClickAnalyticsRepository analyticsRepository;

    @Test
    void testItWorks() {
        Assertions.assertTrue(application.isRunning());
    }

    @Test
    void createsAndRedirectsPersistedUrl() {
        var response = client.toBlocking().exchange(
                HttpRequest.POST("/urls", new CreateUrlRequest("https://example.com", null, "abc1234")),
                UrlResponse.class);

        Assertions.assertEquals(HttpStatus.CREATED, response.getStatus());
        var shortUrl = java.net.URI.create(response.body().shortUrl());
        Assertions.assertEquals("http", shortUrl.getScheme());
        Assertions.assertNotNull(shortUrl.getHost());
        Assertions.assertEquals("/abc1234", shortUrl.getPath());
        var redirect = client.toBlocking().exchange(HttpRequest.GET("/abc1234"));
        Assertions.assertEquals(HttpStatus.FOUND, redirect.getStatus());
        Assertions.assertEquals("https://example.com", redirect.getHeaders().get("Location"));

        var conflict = Assertions.assertThrows(HttpClientResponseException.class, () -> client.toBlocking().exchange(
                HttpRequest.POST("/urls", new CreateUrlRequest("https://example.org", null, "abc1234")),
                String.class));
        Assertions.assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
    }

    @Test
    void duplicateEventsProduceOneAnalyticsClick() {
        client.toBlocking().exchange(
                HttpRequest.POST("/urls", new CreateUrlRequest("https://analytics.example", null, "ana1234")),
                UrlResponse.class);
        var event = new ClickEvent(UUID.randomUUID(), "ana1234",
                Instant.parse("2026-01-02T12:00:00Z"));
        analyticsRepository.save(event);
        analyticsRepository.save(event);

        var response = client.toBlocking().retrieve(
                HttpRequest.GET("/ana1234/analytics?from=2026-01-02&to=2026-01-02"),
                AnalyticsResponse.class);

        Assertions.assertEquals(1, response.totalClicks());
        Assertions.assertEquals(1, response.daily().size());
    }

    @Test
    void listsNamedUrlsNewestFirstWithClickTotalsAndPagination() {
        client.toBlocking().exchange(
                HttpRequest.POST("/urls", new CreateUrlRequest("https://first.example", null, "lst1234", "First")),
                UrlResponse.class);
        client.toBlocking().exchange(
                HttpRequest.POST("/urls", new CreateUrlRequest("https://second.example", null, "lst1235", null)),
                UrlResponse.class);
        analyticsRepository.save(new ClickEvent(UUID.randomUUID(), "lst1234",
                Instant.parse("2026-01-02T12:00:00Z")));

        var response = client.toBlocking().retrieve(
                HttpRequest.GET("/urls?limit=100&offset=0"), UrlListResponse.class);

        var secondIndex = response.items().stream().map(UrlListResponse.Item::code)
                .toList().indexOf("lst1235");
        var firstIndex = response.items().stream().map(UrlListResponse.Item::code)
                .toList().indexOf("lst1234");
        Assertions.assertTrue(secondIndex >= 0 && firstIndex > secondIndex);
        Assertions.assertTrue(response.total() >= 2);
        var first = response.items().stream().filter(item -> item.code().equals("lst1234")).findFirst().orElseThrow();
        Assertions.assertEquals("First", first.name());
        Assertions.assertEquals(1, first.clicks());
    }

    @Test
    void rejectsInvalidRecentUrlPagination() {
        var exception = Assertions.assertThrows(HttpClientResponseException.class,
                () -> client.toBlocking().retrieve(HttpRequest.GET("/urls?limit=0")));
        Assertions.assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void exposesPrometheusMetrics() {
        var metrics = client.toBlocking().retrieve(HttpRequest.GET("/prometheus"), String.class);
        Assertions.assertTrue(metrics.contains("url_shortener_http_requests_total"));
    }

    @Test
    void propagatesSafeRequestIdAndReplacesUnsafeValues() {
        var safe = Assertions.assertThrows(HttpClientResponseException.class, () -> client.toBlocking().exchange(
                HttpRequest.GET("/missing").header("X-Request-ID", "flow-123")));
        Assertions.assertEquals("flow-123", safe.getResponse().getHeaders().get("X-Request-ID"));

        var unsafe = Assertions.assertThrows(HttpClientResponseException.class, () -> client.toBlocking().exchange(
                HttpRequest.GET("/missing").header("X-Request-ID", "contains spaces")));
        var generated = unsafe.getResponse().getHeaders().get("X-Request-ID");
        Assertions.assertNotNull(generated);
        Assertions.assertNotEquals("contains spaces", generated);
        Assertions.assertTrue(generated.matches("[A-Za-z0-9._-]{1,64}"));
    }

}
