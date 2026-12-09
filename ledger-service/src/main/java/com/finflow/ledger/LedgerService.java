package com.finflow.ledger;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class LedgerService {

    private final LedgerEntryRepository entries;

    public LedgerService(LedgerEntryRepository entries) {
        this.entries = entries;
    }

    @Transactional
    public List<LedgerEntry> record(PostingRequest req) {
        if (req.debitAccountId().equals(req.creditAccountId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "debit and credit accounts must differ");
        }
        if (entries.existsByTransferId(req.transferId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "transfer already recorded");
        }
        String currency = (req.currency() == null || req.currency().isBlank()) ? "INR" : req.currency();

        LedgerEntry debit = new LedgerEntry(req.transferId(), req.debitAccountId(), Direction.DEBIT, req.amount(), currency);
        LedgerEntry credit = new LedgerEntry(req.transferId(), req.creditAccountId(), Direction.CREDIT, req.amount(), currency);

        // The invariant that makes this a ledger: the two sides net to zero.
        BigDecimal net = debit.signedAmount().add(credit.signedAmount());
        if (net.signum() != 0) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "posting does not balance");
        }

        return entries.saveAll(List.of(debit, credit));
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> forAccount(UUID accountId) {
        return entries.findByAccountIdOrderByCreatedAtAsc(accountId);
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> forTransfer(UUID transferId) {
        return entries.findByTransferIdOrderByCreatedAtAsc(transferId);
    }
}
