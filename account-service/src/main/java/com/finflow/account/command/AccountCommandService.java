package com.finflow.account.command;

import com.finflow.account.domain.AccountAggregate;
import com.finflow.account.domain.AccountEvent;
import com.finflow.account.store.EventStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Handles the three commands. Each one: load the history, rebuild the aggregate,
 * check the invariant, then append a new event. It returns the freshly folded state.
 */
@Service
public class AccountCommandService {

    private final EventStore eventStore;

    public AccountCommandService(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    public AccountAggregate open(String ownerName, BigDecimal openingBalance, String currency) {
        UUID id = UUID.randomUUID();
        AccountEvent event = new AccountEvent.AccountOpened(id, ownerName, currency, openingBalance);
        eventStore.append(id, 0, List.of(event));
        return AccountAggregate.rehydrate(List.of(event));
    }

    public AccountAggregate credit(UUID accountId, BigDecimal amount) {
        AccountAggregate account = loadExisting(accountId);
        AccountEvent event = new AccountEvent.MoneyCredited(accountId, amount);
        eventStore.append(accountId, account.getVersion(), List.of(event));
        account.apply(event);
        return account;
    }

    public AccountAggregate debit(UUID accountId, BigDecimal amount) {
        AccountAggregate account = loadExisting(accountId);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "insufficient funds");
        }
        AccountEvent event = new AccountEvent.MoneyDebited(accountId, amount);
        eventStore.append(accountId, account.getVersion(), List.of(event));
        account.apply(event);
        return account;
    }

    private AccountAggregate loadExisting(UUID accountId) {
        List<AccountEvent> history = eventStore.load(accountId);
        if (history.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found");
        }
        return AccountAggregate.rehydrate(history);
    }
}
