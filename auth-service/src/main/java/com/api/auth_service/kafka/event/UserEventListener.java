package com.api.auth_service.kafka.event;

import com.api.auth_service.kafka.event.UserRegisteredEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserEventListener {

    private final String topic;

    public UserEventListener(
            @Value("${app.kafka.topics.user-registered:user.registered.v1}") String topic
    ) {
        this.topic = topic;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.user-registered:user.registered.v1}",
            groupId = "${spring.kafka.consumer.group-id:auth-service-audit}"
    )
    public void handleUserRegisteredEvent(UserRegisteredEvent event) {
        if (event == null || event.eventId() == null || event.userId() == null) {
            throw new IllegalArgumentException("User registration event is missing eventId or userId");
        }
        log.info("Kafka event consumed eventId={} userId={} topic={} action=registration-audit",
                event.eventId(), event.userId(), topic);
    }
}
