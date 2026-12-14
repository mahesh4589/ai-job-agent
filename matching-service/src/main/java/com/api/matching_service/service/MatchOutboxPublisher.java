package com.api.matching_service.service;

import com.api.matching_service.model.MatchOutboxEvent;
import com.api.matching_service.repository.MatchOutboxRepository;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name={"matching.kafka.enabled","matching.outbox.enabled"},havingValue="true",matchIfMissing=true)
public class MatchOutboxPublisher {
    private static final Logger log=LoggerFactory.getLogger(MatchOutboxPublisher.class);
    private final MatchOutboxRepository repository;private final KafkaTemplate<String,String> kafka;
    public MatchOutboxPublisher(MatchOutboxRepository repository,KafkaTemplate<String,String> kafka){this.repository=repository;this.kafka=kafka;}
    @Scheduled(fixedDelayString="${matching.outbox.poll-interval-ms:1000}")
    public void publishPending(){List<MatchOutboxEvent> events=repository.findTop50ByPublishedAtIsNullAndAttemptsLessThanOrderByCreatedAtAsc(10);events.forEach(this::publishOne);}
    private void publishOne(MatchOutboxEvent event){
        try{SendResult<String,String> result=kafka.send(event.getTopic(),event.getMessageKey(),event.getPayload()).get(10,TimeUnit.SECONDS);event.markPublished();repository.save(event);RecordMetadata m=result.getRecordMetadata();log.info("Match event published eventId={} topic={} partition={} offset={}",event.getId(),m.topic(),m.partition(),m.offset());}
        catch(InterruptedException e){Thread.currentThread().interrupt();failed(event,e);}catch(Exception e){failed(event,e);}
    }
    private void failed(MatchOutboxEvent event,Exception e){event.markFailed(e.getClass().getSimpleName());repository.save(event);log.warn("Match event publish failed eventId={} topic={} attempts={} errorType={}",event.getId(),event.getTopic(),event.getAttempts(),e.getClass().getSimpleName());}
}
