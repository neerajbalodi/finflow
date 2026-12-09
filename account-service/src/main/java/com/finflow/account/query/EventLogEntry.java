package com.finflow.account.query;

import java.time.Instant;

/** A single row of the event log, exposed for teaching: this is what the balance folds over. */
public record EventLogEntry(int sequence, String eventType, String payload, Instant occurredAt) {
}
