package com.finflow.transfer.saga;

import com.finflow.transfer.client.AccountClient;
import com.finflow.transfer.client.AccountOperationException;
import com.finflow.transfer.client.LedgerClient;
import com.finflow.transfer.client.LedgerOperationException;
import com.finflow.transfer.domain.Transfer;
import com.finflow.transfer.domain.TransferRepository;
import com.finflow.transfer.domain.TransferStatus;
import com.finflow.transfer.events.TransferEvent;
import com.finflow.transfer.events.TransferEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The money-transfer saga orchestrator.
 *
 *   (1) debit sender   (2) credit receiver   (3) record in ledger   -> completed
 *
 * There is no cross-service transaction: once step 1 commits in account-service,
 * the only way to "undo" it is a NEW compensating action - a refund. Each step
 * past the first therefore knows how to unwind the steps before it.
 *
 * reverse() is a second, asynchronous saga: it runs when fraud-service flags a
 * completed transfer, and claws the money back.
 */
@Service
public class TransferSagaService {

    private static final Logger log = LoggerFactory.getLogger(TransferSagaService.class);

    private final TransferRepository transfers;
    private final AccountClient accounts;
    private final LedgerClient ledger;
    private final TransferEventPublisher events;

    public TransferSagaService(TransferRepository transfers, AccountClient accounts,
                               LedgerClient ledger, TransferEventPublisher events) {
        this.transfers = transfers;
        this.accounts = accounts;
        this.ledger = ledger;
        this.events = events;
    }

    public Transfer transfer(UUID fromAccount, UUID toAccount, BigDecimal amount, String currency) {
        if (fromAccount.equals(toAccount)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cannot transfer to the same account");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be positive");
        }

        Transfer transfer = transfers.save(new Transfer(fromAccount, toAccount, amount, currency));
        events.publish(TransferEvent.of("TransferRequested", transfer));
        log.info("saga {} started: {} -> {} amount {}", transfer.getId(), fromAccount, toAccount, amount);

        // ----- step 1: debit the sender -----
        try {
            accounts.debit(fromAccount, amount);
        } catch (AccountOperationException ex) {
            return fail(transfer, "debit failed: " + ex.getMessage());
        }

        // ----- step 2: credit the receiver -----
        try {
            accounts.credit(toAccount, amount);
        } catch (AccountOperationException ex) {
            compensate(() -> accounts.credit(fromAccount, amount), transfer, "refund sender after failed credit");
            return fail(transfer, "credit failed, sender refunded: " + ex.getMessage());
        }

        // ----- step 3: record the double-entry in the ledger -----
        try {
            ledger.record(transfer.getId(), fromAccount, toAccount, amount, transfer.getCurrency());
        } catch (LedgerOperationException ex) {
            compensate(() -> accounts.credit(fromAccount, amount), transfer, "refund sender after failed ledger");
            compensate(() -> accounts.debit(toAccount, amount), transfer, "reverse receiver after failed ledger");
            return fail(transfer, "ledger failed, transfer reversed: " + ex.getMessage());
        }

        transfer.markCompleted();
        transfers.save(transfer);
        events.publish(TransferEvent.of("TransferCompleted", transfer));
        log.info("saga {} completed", transfer.getId());
        return transfer;
    }

    /** Fraud claw-back: move the money back the other way and record a reversing posting. */
    public Transfer reverse(UUID transferId, String reason) {
        Transfer transfer = transfers.findById(transferId).orElse(null);
        if (transfer == null) {
            log.warn("reverse: transfer {} not found", transferId);
            return null;
        }
        if (transfer.getStatus() != TransferStatus.COMPLETED) {
            // idempotent: only a completed transfer can be reversed
            log.info("reverse: transfer {} is {}, nothing to do", transferId, transfer.getStatus());
            return transfer;
        }

        compensate(() -> accounts.debit(transfer.getToAccount(), transfer.getAmount()), transfer, "debit receiver (claw-back)");
        compensate(() -> accounts.credit(transfer.getFromAccount(), transfer.getAmount()), transfer, "credit sender (claw-back)");

        try {
            // reversing entry gets its own id: debit the receiver, credit the sender
            ledger.record(UUID.randomUUID(), transfer.getToAccount(), transfer.getFromAccount(),
                    transfer.getAmount(), transfer.getCurrency());
        } catch (LedgerOperationException ex) {
            log.error("reverse: ledger reversal failed for {}: {}", transferId, ex.getMessage());
        }

        transfer.markReversed(reason);
        transfers.save(transfer);
        events.publish(TransferEvent.of("TransferReversed", transfer));
        log.info("saga {} reversed: {}", transferId, reason);
        return transfer;
    }

    private Transfer fail(Transfer transfer, String reason) {
        transfer.markFailed(reason);
        transfers.save(transfer);
        events.publish(TransferEvent.of("TransferFailed", transfer));
        log.warn("saga {} failed: {}", transfer.getId(), reason);
        return transfer;
    }

    private void compensate(Runnable action, Transfer transfer, String what) {
        try {
            action.run();
            log.info("saga {} compensation ok: {}", transfer.getId(), what);
        } catch (RuntimeException ex) {
            log.error("saga {} COMPENSATION FAILED: {} - {}", transfer.getId(), what, ex.getMessage());
        }
    }

    public Transfer find(UUID id) {
        return transfers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "transfer not found"));
    }
}
