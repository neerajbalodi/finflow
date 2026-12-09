package com.finflow.account.store;

import com.finflow.account.domain.AccountEvent;

import java.util.UUID;

/**
 * What travels on Kafka: the event plus the metadata a consumer needs -
 * which account, and which sequence number (so the projector can stay idempotent).
 */
public record EventEnvelope(UUID accountId, int sequence, AccountEvent event) {
}
