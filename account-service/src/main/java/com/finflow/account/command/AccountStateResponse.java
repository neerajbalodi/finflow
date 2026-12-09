package com.finflow.account.command;

import com.finflow.account.domain.AccountAggregate;

import java.math.BigDecimal;
import java.util.UUID;

/** What a command returns: state computed straight from the event fold - always current. */
public record AccountStateResponse(
        UUID id,
        String ownerName,
        BigDecimal balance,
        String currency,
        int version
) {
    static AccountStateResponse from(AccountAggregate a) {
        return new AccountStateResponse(a.getId(), a.getOwnerName(), a.getBalance(), a.getCurrency(), a.getVersion());
    }
}
