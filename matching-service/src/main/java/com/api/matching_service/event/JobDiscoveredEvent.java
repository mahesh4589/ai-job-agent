package com.api.matching_service.event;

import java.time.Instant;
import java.util.UUID;

public record JobDiscoveredEvent(UUID eventId, String eventType, Instant occurredAt, JobData job) {
    public record JobData(UUID id, String source, String externalId, String title, String company,
                          String location, String description, String url, String employmentType, Instant postedAt) {}
}
