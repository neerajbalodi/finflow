package com.finflow.ledger;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ledger")
public class LedgerController {

    private final LedgerService ledger;

    public LedgerController(LedgerService ledger) {
        this.ledger = ledger;
    }

    @PostMapping("/postings")
    public ResponseEntity<List<LedgerEntryResponse>> post(@Valid @RequestBody PostingRequest req) {
        List<LedgerEntryResponse> body = ledger.record(req).stream().map(LedgerEntryResponse::from).toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping("/accounts/{accountId}")
    public List<LedgerEntryResponse> forAccount(@PathVariable UUID accountId) {
        return ledger.forAccount(accountId).stream().map(LedgerEntryResponse::from).toList();
    }

    @GetMapping("/transfers/{transferId}")
    public List<LedgerEntryResponse> forTransfer(@PathVariable UUID transferId) {
        return ledger.forTransfer(transferId).stream().map(LedgerEntryResponse::from).toList();
    }
}
