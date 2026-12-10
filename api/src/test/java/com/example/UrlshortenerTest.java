package com.example;

import com.example.url.api.CreateUrlRequest;
import com.example.url.api.UrlResponse;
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

@MicronautTest
class UrlshortenerTest {

    @Inject
    EmbeddedApplication<?> application;

    @Inject
    @Client("/")
    HttpClient client;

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
        var redirect = client.toBlocking().exchange(HttpRequest.GET("/abc1234"));
        Assertions.assertEquals(HttpStatus.FOUND, redirect.getStatus());
        Assertions.assertEquals("https://example.com", redirect.getHeaders().get("Location"));

        var conflict = Assertions.assertThrows(HttpClientResponseException.class, () -> client.toBlocking().exchange(
                HttpRequest.POST("/urls", new CreateUrlRequest("https://example.org", null, "abc1234")),
                String.class));
        Assertions.assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
    }

}
