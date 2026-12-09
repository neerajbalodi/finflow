package com.finflow.fraud.stream;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class FlaggedTopicConfig {

    @Bean
    public NewTopic transferFlaggedTopic() {
        return TopicBuilder.name("transfer.flagged")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
