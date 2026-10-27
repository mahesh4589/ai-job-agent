package com.api.notificaton_service.kafka.consumer;

import com.api.notificaton_service.kafka.event.OtpRequestedEvent;
import com.api.notificaton_service.service.OtpEmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class OtpRequestedListener {
    private static final Logger log = LoggerFactory.getLogger(OtpRequestedListener.class);

    private final ObjectMapper objectMapper;
    private final OtpEmailService otpEmailService;

    public OtpRequestedListener(
            ObjectMapper objectMapper,
            OtpEmailService otpEmailService
    ) {
        this.objectMapper = objectMapper;
        this.otpEmailService = otpEmailService;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.otp-requested}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(
            String message,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset
    ) throws Exception {
        String eventId = "unknown";
        try {
            OtpRequestedEvent event = objectMapper.readValue(message, OtpRequestedEvent.class);
            if (event == null || event.eventId() == null || event.eventId().isBlank()) {
                throw new IllegalArgumentException("OTP event is missing eventId");
            }
            eventId = event.eventId();
            log.info("Kafka event consumed eventId={} topic={} offset={} purpose={}",
                    eventId, topic, offset, event.purpose());
            otpEmailService.sendOtp(event);
            log.info("Notification delivered eventId={} topic={} channel=email purpose={}",
                    eventId, topic, event.purpose());
        } catch (Exception exception) {
            log.error("Kafka event processing failed eventId={} topic={} offset={} errorType={}",
                    eventId, topic, offset, exception.getClass().getSimpleName());
            throw exception;
        }
    }
}
