package com.finflow.transfer.events;

import com.finflow.transfer.domain.Transfer;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Published to the "transfer.events" topic. Phase 4's notification-service and
 * fraud-service will consume these; for now they let you watch the saga on Kafka.
 */
public record TransferEvent(
        String type,          // TransferRequested | TransferCompleted | TransferFailed
        UUID transferId,
        UUID fromAccount,
        UUID toAccount,
        BigDecimal amount,
        String currency,
        String status,
        String reason
) {
    public static TransferEvent of(String type, Transfer t) {
        return new TransferEvent(
                type, t.getId(), t.getFromAccount(), t.getToAccount(),
                t.getAmount(), t.getCurrency(), t.getStatus().name(), t.getFailureReason());
    }
}
