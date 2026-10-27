package com.api.resume_service.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "resume.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class ResumeParseRequestedListener {
    private static final Logger log = LoggerFactory.getLogger(ResumeParseRequestedListener.class);
    private final ObjectMapper objectMapper;

    public ResumeParseRequestedListener(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }

    @KafkaListener(topics = "${resume.kafka.topics.parse-requested:resume.parse.requested.v1}",
            groupId = "${spring.kafka.consumer.group-id:resume-service}")
    public void onParseRequested(
            String payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset
    ) throws Exception {
        String eventId = "unknown";
        try {
            JsonNode event = objectMapper.readTree(payload);
            eventId = requiredText(event, "eventId");
            String resumeId = requiredText(event, "resumeId");
            requiredText(event, "ownerId");
            log.info("Kafka event consumed eventId={} topic={} offset={} resumeId={} action=parse-request-accepted",
                    eventId, topic, offset, resumeId);
            // Parsing and extracted-profile persistence are a separate implementation slice.
        } catch (Exception exception) {
            log.error("Kafka event processing failed eventId={} topic={} offset={} errorType={}",
                    eventId, topic, offset, exception.getClass().getSimpleName());
            throw exception;
        }
    }

    private static String requiredText(JsonNode event, String field) {
        JsonNode value = event.get(field);
        if (value == null || value.asText().isBlank()) {
            throw new IllegalArgumentException("Resume parse event is missing required field: " + field);
        }
        return value.asText();
    }
}
