package com.api.auth_service.kafka.producer;

import com.api.auth_service.kafka.event.OtpRequestedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.core.KafkaTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OtpEventProducer {
    private static final Logger log = LoggerFactory.getLogger(OtpEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public OtpEventProducer(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.otp-requested:otp.requested.v1}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(OtpRequestedEvent event) {
        try {
            SendResult<String, Object> result = kafkaTemplate
                    .send(topic, event.email(), event)
                    .get(10, TimeUnit.SECONDS);
            log.info("Kafka event published eventId={} topic={} partition={} offset={}",
                    event.eventId(), topic, result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.error("Kafka event publish interrupted eventId={} topic={}", event.eventId(), topic);
            throw new IllegalStateException("Interrupted while publishing OTP notification", exception);
        } catch (ExecutionException | TimeoutException exception) {
            log.error("Kafka event publish failed eventId={} topic={} errorType={}",
                    event.eventId(), topic, exception.getClass().getSimpleName());
            throw new IllegalStateException("Could not publish OTP notification", exception);
        }
    }
}
