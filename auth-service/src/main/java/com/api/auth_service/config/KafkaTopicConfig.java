package com.api.auth_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    NewTopic userRegisteredTopic(
            @Value("${app.kafka.topics.user-registered:user.registered.v1}") String topic
    ) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic otpRequestedTopic(
            @Value("${app.kafka.topics.otp-requested:otp.requested.v1}") String topic
    ) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
