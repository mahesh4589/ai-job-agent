package com.api.matching_service.config;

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
@ConditionalOnProperty(name="matching.kafka.enabled",havingValue="true",matchIfMissing=true)
public class KafkaConfiguration {
    private static final Logger log=LoggerFactory.getLogger(KafkaConfiguration.class);
    @Bean ProducerFactory<String,String> producerFactory(@Value("${spring.kafka.bootstrap-servers}")String brokers){
        Map<String,Object> c=new HashMap<>();c.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,brokers);c.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,StringSerializer.class);c.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,StringSerializer.class);c.put(ProducerConfig.ACKS_CONFIG,"all");c.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,true);c.put(ProducerConfig.RETRIES_CONFIG,Integer.MAX_VALUE);return new DefaultKafkaProducerFactory<>(c);
    }
    @Bean KafkaTemplate<String,String> matchingKafkaTemplate(ProducerFactory<String,String> producerFactory){return new KafkaTemplate<>(producerFactory);}
    @Bean ConsumerFactory<String,String> consumerFactory(@Value("${spring.kafka.bootstrap-servers}")String brokers,@Value("${spring.kafka.consumer.group-id:matching-service}")String group){
        Map<String,Object> c=new HashMap<>();c.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,brokers);c.put(ConsumerConfig.GROUP_ID_CONFIG,group);c.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);c.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,StringDeserializer.class);c.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,false);c.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,"earliest");return new DefaultKafkaConsumerFactory<>(c);
    }
    @Bean ConcurrentKafkaListenerContainerFactory<String,String> kafkaListenerContainerFactory(ConsumerFactory<String,String> consumerFactory,CommonErrorHandler matchingKafkaErrorHandler){
        var f=new ConcurrentKafkaListenerContainerFactory<String,String>();f.setConsumerFactory(consumerFactory);f.setCommonErrorHandler(matchingKafkaErrorHandler);return f;
    }
    @Bean CommonErrorHandler matchingKafkaErrorHandler(KafkaTemplate<String,String> kafka,@Value("${matching.kafka.topics.dlt:matching.events.v1-dlt}")String dlt){
        var recoverer=new DeadLetterPublishingRecoverer(kafka,(record,error)->{log.error("Matching input exhausted retries topic={} dlt={} partition={} errorType={}",record.topic(),dlt,record.partition(),error.getClass().getSimpleName());return new TopicPartition(dlt,record.partition());});
        return new DefaultErrorHandler(recoverer,new FixedBackOff(1_000L,2L));
    }
    @Bean NewTopic resumeParsedInputTopic(@Value("${matching.kafka.topics.resume-parsed:resume.parsed.v1}")String topic){return TopicBuilder.name(topic).partitions(3).replicas(1).build();}
    @Bean NewTopic jobDiscoveredInputTopic(@Value("${matching.kafka.topics.job-discovered:job.discovered.v1}")String topic){return TopicBuilder.name(topic).partitions(3).replicas(1).build();}
    @Bean NewTopic completedTopic(@Value("${matching.kafka.topics.completed:job.match.completed.v1}")String topic){return TopicBuilder.name(topic).partitions(3).replicas(1).build();}
    @Bean NewTopic deadLetterTopic(@Value("${matching.kafka.topics.dlt:matching.events.v1-dlt}")String topic){return TopicBuilder.name(topic).partitions(3).replicas(1).build();}
}



