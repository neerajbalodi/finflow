package com.finflow.account.domain;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The immutable facts that can happen to an account. The balance is never stored
 * directly - it is the result of folding these events in order (see AccountAggregate).
 *
 * The Jackson annotations write a "type" discriminator into the JSON, so the same
 * payload round-trips through the event log and Kafka and back into the right record.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = AccountEvent.AccountOpened.class, name = "AccountOpened"),
        @JsonSubTypes.Type(value = AccountEvent.MoneyCredited.class, name = "MoneyCredited"),
        @JsonSubTypes.Type(value = AccountEvent.MoneyDebited.class, name = "MoneyDebited")
})
public sealed interface AccountEvent {

    UUID accountId();

    record AccountOpened(UUID accountId, String ownerName, String currency, BigDecimal openingBalance)
            implements AccountEvent {
    }

    record MoneyCredited(UUID accountId, BigDecimal amount) implements AccountEvent {
    }

    record MoneyDebited(UUID accountId, BigDecimal amount) implements AccountEvent {
    }
}
