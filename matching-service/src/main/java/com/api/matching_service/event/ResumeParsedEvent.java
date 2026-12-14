package com.api.matching_service.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ResumeParsedEvent(UUID eventId, String eventType, Instant occurredAt, UUID resumeId,
                                String ownerId, String status, List<SkillTag> skills,
                                List<SkillTag> technologies, String parserVersion) {
    public record SkillTag(String name, String category) {}
}
