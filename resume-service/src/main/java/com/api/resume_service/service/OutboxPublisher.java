package com.api.resume_service.service;

import com.api.resume_service.model.OutboxEvent;
import com.api.resume_service.repository.OutboxEventRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(name={"resume.kafka.enabled", "resume.outbox.enabled"},havingValue="true",matchIfMissing=true)
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafka;

    public OutboxPublisher(OutboxEventRepository repository, KafkaTemplate<String, String> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${resume.outbox.poll-interval-ms:1000}")
    public void publishPending() {
        List<OutboxEvent> batch = repository
                .findTop50ByPublishedAtIsNullAndAttemptsLessThanOrderByCreatedAtAsc(10);
        for (OutboxEvent event : batch) {
            publishOne(event);
        }
    }

    public void publishOne(OutboxEvent event) {
        try {
            SendResult<String, String> result = kafka
                    .send(event.getTopic(), event.getAggregateId(), event.getPayload())
                    .get(10, TimeUnit.SECONDS);
            event.markPublished();
            repository.save(event);
            RecordMetadata metadata = result.getRecordMetadata();
            log.info("Outbox event published eventId={} aggregateId={} topic={} partition={} offset={}",
                    event.getId(), event.getAggregateId(), metadata.topic(),
                    metadata.partition(), metadata.offset());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            recordFailure(event, exception);
        } catch (ExecutionException | TimeoutException exception) {
            recordFailure(event, exception);
        }
    }

    private void recordFailure(OutboxEvent event, Exception exception) {
        event.markFailed(exception.getClass().getSimpleName());
        repository.save(event);
        log.warn("Outbox event publish failed eventId={} topic={} attempt={} errorType={}",
                event.getId(), event.getTopic(), event.getAttempts(), exception.getClass().getSimpleName());
    }
}
