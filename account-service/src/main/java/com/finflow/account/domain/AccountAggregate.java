package com.finflow.account.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * The write-side model. It holds no identity of its own in the database - it is
 * rebuilt from scratch every time by folding its events. That fold IS the balance.
 */
public class AccountAggregate {

    private UUID id;
    private String ownerName;
    private String currency;
    private BigDecimal balance = BigDecimal.ZERO;
    private int version = 0;
    private boolean opened = false;

    public static AccountAggregate rehydrate(List<AccountEvent> history) {
        AccountAggregate aggregate = new AccountAggregate();
        for (AccountEvent event : history) {
            aggregate.apply(event);
        }
        return aggregate;
    }

    public void apply(AccountEvent event) {
        switch (event) {
            case AccountEvent.AccountOpened e -> {
                this.id = e.accountId();
                this.ownerName = e.ownerName();
                this.currency = e.currency();
                this.balance = e.openingBalance();
                this.opened = true;
            }
            case AccountEvent.MoneyCredited e -> this.balance = this.balance.add(e.amount());
            case AccountEvent.MoneyDebited e -> this.balance = this.balance.subtract(e.amount());
        }
        this.version++;
    }

    public boolean isOpened() {
        return opened;
    }

    public UUID getId() {
        return id;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public int getVersion() {
        return version;
    }
}
