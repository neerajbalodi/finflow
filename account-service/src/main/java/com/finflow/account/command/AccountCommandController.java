package com.finflow.account.command;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/**
 * The write side. Every call appends events and returns the freshly folded state.
 * Reads are served separately by AccountQueryController, from the projection (CQRS).
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountCommandController {

    private final AccountCommandService commands;

    public AccountCommandController(AccountCommandService commands) {
        this.commands = commands;
    }

    @PostMapping
    public ResponseEntity<AccountStateResponse> open(@Valid @RequestBody OpenAccountRequest req) {
        String currency = (req.currency() == null || req.currency().isBlank()) ? "INR" : req.currency();
        var account = commands.open(req.ownerName(), req.openingBalance(), currency);
        return ResponseEntity
                .created(URI.create("/api/accounts/" + account.getId()))
                .body(AccountStateResponse.from(account));
    }

    @PostMapping("/{id}/credit")
    public AccountStateResponse credit(@PathVariable UUID id, @Valid @RequestBody AmountRequest req) {
        return AccountStateResponse.from(commands.credit(id, req.amount()));
    }

    @PostMapping("/{id}/debit")
    public AccountStateResponse debit(@PathVariable UUID id, @Valid @RequestBody AmountRequest req) {
        return AccountStateResponse.from(commands.debit(id, req.amount()));
    }
}
