package com.finflow.transfer.web;

import com.finflow.transfer.domain.Transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID id,
        UUID fromAccount,
        UUID toAccount,
        BigDecimal amount,
        String currency,
        String status,
        String failureReason,
        Instant createdAt,
        Instant completedAt
) {
    static TransferResponse from(Transfer t) {
        return new TransferResponse(
                t.getId(), t.getFromAccount(), t.getToAccount(), t.getAmount(), t.getCurrency(),
                t.getStatus().name(), t.getFailureReason(), t.getCreatedAt(), t.getCompletedAt());
    }
}
