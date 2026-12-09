package com.finflow.account.query;

import com.finflow.account.store.StoredEventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * The read side. Balances come from the projection (account_view). The /events
 * endpoint exposes the raw log so students can see the facts the balance folds over.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountQueryController {

    private final AccountViewRepository views;
    private final StoredEventRepository events;

    public AccountQueryController(AccountViewRepository views, StoredEventRepository events) {
        this.views = views;
        this.events = events;
    }

    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable UUID id) {
        return views.findById(id)
                .map(AccountResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found (or projection not caught up yet)"));
    }

    @GetMapping
    public List<AccountResponse> list() {
        return views.findAll().stream().map(AccountResponse::from).toList();
    }

    @GetMapping("/{id}/events")
    public List<EventLogEntry> events(@PathVariable UUID id) {
        return events.findByAccountIdOrderBySequenceAsc(id).stream()
                .map(e -> new EventLogEntry(e.getSequence(), e.getEventType(), e.getPayload(), e.getOccurredAt()))
                .toList();
    }
}
