package com.example.url.analytics;

import io.micronaut.context.annotation.Requires;
import io.micronaut.configuration.kafka.annotation.KafkaKey;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;
import jakarta.inject.Singleton;

@KafkaClient
interface ClickEventKafkaClient {
    @Topic("${app.kafka.topic}")
    void publish(@KafkaKey String code, ClickEvent event);
}

@Singleton
@Requires(property = "app.kafka.enabled", notEquals = "false")
public class KafkaClickEventPublisher implements ClickEventPublisher {
    private final ClickEventKafkaClient client;

    public KafkaClickEventPublisher(ClickEventKafkaClient client) {
        this.client = client;
    }

    @Override
    public void publish(ClickEvent event) {
        client.publish(event.code(), event);
    }
}
