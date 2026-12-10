package com.example.url.analytics;

import io.micronaut.configuration.kafka.annotation.KafkaListener;
import io.micronaut.configuration.kafka.annotation.Topic;
import io.micronaut.context.annotation.Requires;
import jakarta.inject.Singleton;
import com.example.url.observability.UrlMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Singleton
@Requires(property = "app.kafka.enabled", notEquals = "false")
@KafkaListener(groupId = "${app.kafka.consumer.group}")
public class ClickEventConsumer {
    private final ClickAnalyticsRepository repository;
    private final UrlMetrics metrics;
    private static final Logger LOG = LoggerFactory.getLogger(ClickEventConsumer.class);

    public ClickEventConsumer(ClickAnalyticsRepository repository, UrlMetrics metrics) {
        this.repository = repository;
        this.metrics = metrics;
    }

    @Topic("${app.kafka.topic}")
    public void consume(ClickEvent event) {
        try {
            LOG.debug("Kafka consume started operation=consume eventId={}",
                    event == null ? "missing" : event.eventId());
            if (event == null || event.eventId() == null || event.code() == null
                    || event.code().isBlank() || event.occurredAt() == null) {
                throw new IllegalArgumentException("Invalid click event");
            }
            repository.save(event);
            metrics.kafka("consume", "url-clicks", "success");
            LOG.debug("Kafka consume completed operation=consume result=success eventId={}", event.eventId());
        } catch (RuntimeException exception) {
            metrics.kafka("consume", "url-clicks", "failure");
            LOG.error("Kafka click event consumption failed", exception);
            throw exception;
        }
    }
}
