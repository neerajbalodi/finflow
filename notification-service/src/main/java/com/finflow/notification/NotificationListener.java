package com.finflow.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * The simplest consumer in the system: it reacts to transfer events and logs a
 * simulated email/SMS. It shows events fanning out - fraud-service and this service
 * both read transfer.events, independently, each with its own consumer group.
 */
@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    @KafkaListener(topics = "transfer.events", groupId = "notification")
    public void onTransferEvent(String message) {
        log.info("[notify] transfer event: {}", message);
    }

    @KafkaListener(topics = "transfer.flagged", groupId = "notification")
    public void onFlagged(String message) {
        log.warn("[notify] FRAUD ALERT - transfer flagged: {}", message);
    }
}
