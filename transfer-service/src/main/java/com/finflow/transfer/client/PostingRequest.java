package com.finflow.transfer.client;

import java.math.BigDecimal;
import java.util.UUID;

public record PostingRequest(
        UUID transferId,
        UUID debitAccountId,
        UUID creditAccountId,
        BigDecimal amount,
        String currency
) {
}
