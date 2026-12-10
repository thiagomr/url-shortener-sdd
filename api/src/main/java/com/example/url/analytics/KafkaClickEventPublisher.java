package com.example.url.analytics;

import io.micronaut.context.annotation.Requires;
import io.micronaut.configuration.kafka.annotation.KafkaKey;
import io.micronaut.configuration.kafka.annotation.KafkaClient;
import io.micronaut.configuration.kafka.annotation.Topic;
import jakarta.inject.Singleton;
import com.example.url.observability.UrlMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@KafkaClient
interface ClickEventKafkaClient {
    @Topic("${app.kafka.topic}")
    void publish(@KafkaKey String code, ClickEvent event);
}

@Singleton
@Requires(property = "app.kafka.enabled", notEquals = "false")
public class KafkaClickEventPublisher implements ClickEventPublisher {
    private final ClickEventKafkaClient client;
    private final UrlMetrics metrics;
    private static final Logger LOG = LoggerFactory.getLogger(KafkaClickEventPublisher.class);

    public KafkaClickEventPublisher(ClickEventKafkaClient client, UrlMetrics metrics) {
        this.client = client;
        this.metrics = metrics;
    }

    @Override
    public void publish(ClickEvent event) {
        try {
            LOG.debug("Kafka publish started operation=publish eventId={}", event.eventId());
            client.publish(event.code(), event);
            metrics.kafka("publish", "url-clicks", "success");
            LOG.debug("Kafka publish completed operation=publish result=success eventId={}", event.eventId());
        } catch (RuntimeException exception) {
            metrics.kafka("publish", "url-clicks", "failure");
            LOG.error("Kafka click event publish failed", exception);
            throw exception;
        }
    }
}
