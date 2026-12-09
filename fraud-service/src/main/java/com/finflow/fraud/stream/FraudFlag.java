package com.finflow.fraud.stream;

import java.math.BigDecimal;

/** Published to transfer.flagged when a transfer looks suspicious. */
public record FraudFlag(
        String transferId,
        BigDecimal amount,
        String reason
) {
}
