package com.finflow.account.config;

import com.finflow.account.store.EventStore;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic accountEventsTopic() {
        return TopicBuilder.name(EventStore.TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
