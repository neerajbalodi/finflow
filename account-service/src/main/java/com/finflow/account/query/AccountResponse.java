package com.finflow.account.query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Read model served to clients. */
public record AccountResponse(
        UUID id,
        String ownerName,
        BigDecimal balance,
        String currency,
        int lastSequence,
        Instant updatedAt
) {
    static AccountResponse from(AccountView v) {
        return new AccountResponse(
                v.getAccountId(), v.getOwnerName(), v.getBalance(), v.getCurrency(), v.getLastSequence(), v.getUpdatedAt());
    }
}
