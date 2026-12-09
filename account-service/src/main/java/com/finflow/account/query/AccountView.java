package com.finflow.account.query;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The read model (CQRS): a denormalized "current balance" row, maintained by
 * AccountProjector as it consumes events from Kafka. Commands never touch it.
 */
@Entity
@Table(name = "account_view")
public class AccountView {

    @Id
    @Column(name = "account_id")
    private UUID accountId;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "last_sequence", nullable = false)
    private int lastSequence;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AccountView() {
    }

    public AccountView(UUID accountId, String ownerName, BigDecimal balance, String currency, int lastSequence) {
        this.accountId = accountId;
        this.ownerName = ownerName;
        this.balance = balance;
        this.currency = currency;
        this.lastSequence = lastSequence;
        this.updatedAt = Instant.now();
    }

    public void applyCredit(BigDecimal amount, int sequence) {
        this.balance = this.balance.add(amount);
        this.lastSequence = sequence;
        this.updatedAt = Instant.now();
    }

    public void applyDebit(BigDecimal amount, int sequence) {
        this.balance = this.balance.subtract(amount);
        this.lastSequence = sequence;
        this.updatedAt = Instant.now();
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getCurrency() {
        return currency;
    }

    public int getLastSequence() {
        return lastSequence;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
