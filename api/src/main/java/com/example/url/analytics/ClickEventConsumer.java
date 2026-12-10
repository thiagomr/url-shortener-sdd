package com.example.url.analytics;

import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.context.annotation.Requires;
import jakarta.inject.Singleton;

@Singleton
@Requires(property = "app.kafka.enabled", notEquals = "false")
@KafkaListener(groupId = "${app.kafka.consumer.group}")
public class ClickEventConsumer {
    private final ClickAnalyticsRepository repository;

    public ClickEventConsumer(ClickAnalyticsRepository repository) {
        this.repository = repository;
    }

    @Topic("${app.kafka.topic}")
    public void consume(ClickEvent event) {
        if (event == null || event.eventId() == null || event.code() == null
                || event.code().isBlank() || event.occurredAt() == null) {
            throw new IllegalArgumentException("Invalid click event");
        }
        repository.save(event);
    }
}
