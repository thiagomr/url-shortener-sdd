package com.example.url.analytics;

import io.micronaut.context.annotation.Requires;
import jakarta.inject.Singleton;

@Singleton
@Requires(property = "app.kafka.enabled", value = "false")
public class NoopClickEventPublisher implements ClickEventPublisher {
    @Override
    public void publish(ClickEvent event) {
    }
}
