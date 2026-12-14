package com.api.matching_service.kafka;

import com.api.matching_service.event.JobDiscoveredEvent;
import com.api.matching_service.event.ResumeParsedEvent;
import com.api.matching_service.service.MatchingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.header.Headers;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="matching.kafka.enabled",havingValue="true",matchIfMissing=true)
public class MatchingEventListener {
    private final ObjectMapper mapper; private final MatchingService service;
    public MatchingEventListener(ObjectMapper mapper,MatchingService service){this.mapper=mapper;this.service=service;}
    @KafkaListener(topics="${matching.kafka.topics.resume-parsed:resume.parsed.v1}",groupId="${spring.kafka.consumer.group-id:matching-service}")
    public void onResume(String payload,@Header(KafkaHeaders.RECEIVED_TOPIC) String topic,@Header(KafkaHeaders.OFFSET) long offset)throws Exception{
        service.acceptResume(mapper.readValue(payload,ResumeParsedEvent.class),topic,offset);
    }
    @KafkaListener(topics="${matching.kafka.topics.job-discovered:job.discovered.v1}",groupId="${spring.kafka.consumer.group-id:matching-service}")
    public void onJob(String payload,@Header(KafkaHeaders.RECEIVED_TOPIC) String topic,@Header(KafkaHeaders.OFFSET) long offset)throws Exception{
        service.acceptJob(mapper.readValue(payload,JobDiscoveredEvent.class),topic,offset);
    }
}

