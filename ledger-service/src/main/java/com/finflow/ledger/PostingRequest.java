package com.finflow.ledger;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/** Record one transfer as a double-entry posting: debit one account, credit the other. */
public record PostingRequest(
        @NotNull UUID transferId,
        @NotNull UUID debitAccountId,
        @NotNull UUID creditAccountId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        String currency
) {
}
