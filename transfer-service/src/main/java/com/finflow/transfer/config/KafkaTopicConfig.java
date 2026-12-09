package com.finflow.transfer.config;

import com.finflow.transfer.events.TransferEventPublisher;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic transferEventsTopic() {
        return TopicBuilder.name(TransferEventPublisher.TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
