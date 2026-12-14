package com.api.resume_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
@ConditionalOnProperty(name = "resume.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConfiguration {
    private static final Logger log = LoggerFactory.getLogger(KafkaConfiguration.class);

    @Bean
    ProducerFactory<String, String> resumeProducerFactory(@Value("${spring.kafka.bootstrap-servers}") String brokers) {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers);
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.ACKS_CONFIG, "all");
        config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        config.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    KafkaTemplate<String, String> resumeKafkaTemplate(ProducerFactory<String, String> resumeProducerFactory) {
        return new KafkaTemplate<>(resumeProducerFactory);
    }

    @Bean
    ConsumerFactory<String, String> resumeConsumerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String brokers,
            @Value("${spring.kafka.consumer.group-id:resume-service}") String groupId) {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, brokers);
        config.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new DefaultKafkaConsumerFactory<>(config);
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(ConsumerFactory<String, String> resumeConsumerFactory, CommonErrorHandler resumeKafkaErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(resumeConsumerFactory);
        factory.setCommonErrorHandler(resumeKafkaErrorHandler);
        return factory;
    }

    @Bean
    CommonErrorHandler resumeKafkaErrorHandler(
            KafkaTemplate<String, String> resumeKafkaTemplate,
            @Value("${resume.kafka.topics.uploaded-dlt:resume.uploaded.v1-dlt}") String deadLetterTopic) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                resumeKafkaTemplate,
                (record, exception) -> {
                    log.error("Kafka event exhausted retries; routing to DLT sourceTopic={} dltTopic={} partition={} errorType={}",
                            record.topic(), deadLetterTopic, record.partition(), exception.getClass().getSimpleName());
                    return new TopicPartition(deadLetterTopic, record.partition());
                }
        );
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 2L));
    }

    @Bean
    NewTopic resumeUploadedTopic(@Value("${resume.kafka.topics.uploaded:resume.uploaded.v1}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic resumeUploadedDeadLetterTopic(
            @Value("${resume.kafka.topics.uploaded-dlt:resume.uploaded.v1-dlt}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic resumeParsedTopic(@Value("${resume.kafka.topics.parsed:resume.parsed.v1}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}


