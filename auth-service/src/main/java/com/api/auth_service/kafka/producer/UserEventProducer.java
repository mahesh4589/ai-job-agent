package com.api.auth_service.kafka.producer;

import com.api.auth_service.kafka.event.UserRegisteredEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class UserEventProducer {
    private static final Logger log = LoggerFactory.getLogger(UserEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public UserEventProducer(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.user-registered:user.registered.v1}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void sendUserCreatedEvent(UserRegisteredEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.userId()), event)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        log.error("Kafka event publish failed eventId={} userId={} topic={} errorType={}",
                                event.eventId(), event.userId(), topic, error.getClass().getSimpleName());
                        return;
                    }
                    RecordMetadata metadata = result.getRecordMetadata();
                    log.info("Kafka event published eventId={} userId={} topic={} partition={} offset={}",
                            event.eventId(), event.userId(), metadata.topic(), metadata.partition(), metadata.offset());
                });
    }
}
