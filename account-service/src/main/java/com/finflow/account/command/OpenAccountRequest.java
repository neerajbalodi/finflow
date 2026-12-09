package com.finflow.account.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OpenAccountRequest(
        @NotBlank String ownerName,
        @NotNull @DecimalMin(value = "0.00") BigDecimal openingBalance,
        String currency
) {
}
