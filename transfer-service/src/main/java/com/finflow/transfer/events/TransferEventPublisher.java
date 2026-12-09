package com.finflow.transfer.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class TransferEventPublisher {

    public static final String TOPIC = "transfer.events";

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public TransferEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.kafka = kafka;
        this.mapper = mapper;
    }

    public void publish(TransferEvent event) {
        try {
            kafka.send(TOPIC, event.transferId().toString(), mapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to serialize transfer event", ex);
        }
    }
}
