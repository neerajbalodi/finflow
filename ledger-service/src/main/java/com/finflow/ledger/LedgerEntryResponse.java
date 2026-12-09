package com.finflow.ledger;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        Long id,
        UUID transferId,
        UUID accountId,
        Direction direction,
        BigDecimal amount,
        String currency,
        Instant createdAt
) {
    static LedgerEntryResponse from(LedgerEntry e) {
        return new LedgerEntryResponse(
                e.getId(), e.getTransferId(), e.getAccountId(), e.getDirection(),
                e.getAmount(), e.getCurrency(), e.getCreatedAt());
    }
}
