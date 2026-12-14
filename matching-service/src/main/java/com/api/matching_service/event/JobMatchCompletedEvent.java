package com.api.matching_service.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JobMatchCompletedEvent(UUID eventId, String eventType, Instant occurredAt, UUID matchId,
                                     UUID resumeId, String ownerId, UUID jobId, String title,
                                     String company, String url, int score, List<String> matchedSkills,
                                     List<String> requiredSkills, List<String> missingSkills) {}
