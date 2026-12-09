package com.finflow.account.store;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finflow.account.domain.AccountEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Appends events to the log (the source of truth) and publishes them to Kafka so
 * the read-side projector - and, in later phases, other services - can react.
 *
 * Teaching note: publishing inside the transaction risks a publish that a rollback
 * cannot take back. The production fix is the transactional "outbox" pattern; we
 * keep it simple here and flag it as a later improvement.
 */
@Service
public class EventStore {

    public static final String TOPIC = "account.events";

    private final StoredEventRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public EventStore(StoredEventRepository repository, KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.repository = repository;
        this.kafka = kafka;
        this.mapper = mapper;
    }

    /** Rebuild an account's history as domain events, in order. */
    public List<AccountEvent> load(UUID accountId) {
        List<AccountEvent> events = new ArrayList<>();
        for (StoredEvent row : repository.findByAccountIdOrderBySequenceAsc(accountId)) {
            events.add(fromJson(row.getPayload(), AccountEvent.class));
        }
        return events;
    }

    /**
     * Append new events after expectedVersion. The unique (account_id, sequence)
     * constraint rejects a stale writer. Each event is then published to Kafka,
     * keyed by accountId so one account's events keep their order on a partition.
     */
    @Transactional
    public void append(UUID accountId, int expectedVersion, List<AccountEvent> newEvents) {
        int sequence = expectedVersion;
        List<EventEnvelope> toPublish = new ArrayList<>();
        for (AccountEvent event : newEvents) {
            sequence++;
            repository.save(new StoredEvent(
                    accountId, sequence, event.getClass().getSimpleName(), toJson(event), Instant.now()));
            toPublish.add(new EventEnvelope(accountId, sequence, event));
        }
        for (EventEnvelope envelope : toPublish) {
            kafka.send(TOPIC, accountId.toString(), toJson(envelope));
        }
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to serialize " + value.getClass().getSimpleName(), ex);
        }
    }

    private <T> T fromJson(String json, Class<T> type) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to deserialize " + type.getSimpleName(), ex);
        }
    }
}
