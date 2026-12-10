package com.example;

import com.example.url.api.CreateUrlRequest;
import com.example.url.api.UrlResponse;
import com.example.url.api.AnalyticsResponse;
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

}
