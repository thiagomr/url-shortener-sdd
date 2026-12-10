package com.example.url.analytics;

import io.micronaut.serde.annotation.Serdeable;
import java.time.Instant;
import java.util.UUID;

@Serdeable
public record ClickEvent(UUID eventId, String code, Instant occurredAt) {
}
