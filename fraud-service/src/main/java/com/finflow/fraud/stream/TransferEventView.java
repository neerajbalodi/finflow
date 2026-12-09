package com.finflow.fraud.stream;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** Just the fields fraud-service needs from a transfer.events message. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TransferEventView(
        String type,
        String transferId,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        String currency,
        String status
) {
}
