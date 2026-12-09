package com.finflow.account.query;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finflow.account.domain.AccountEvent;
import com.finflow.account.store.EventEnvelope;
import com.finflow.account.store.EventStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The read side's engine. It consumes the event stream from Kafka and keeps the
 * account_view table in step. It is idempotent: an event whose sequence it has
 * already applied is ignored, so a duplicate delivery can't double-count money.
 */
@Component
public class AccountProjector {

    private static final Logger log = LoggerFactory.getLogger(AccountProjector.class);

    private final AccountViewRepository views;
    private final ObjectMapper mapper;

    public AccountProjector(AccountViewRepository views, ObjectMapper mapper) {
        this.views = views;
        this.mapper = mapper;
    }

    @KafkaListener(topics = EventStore.TOPIC, groupId = "account-view")
    @Transactional
    public void on(String message) throws Exception {
        EventEnvelope envelope = mapper.readValue(message, EventEnvelope.class);
        AccountEvent event = envelope.event();
        int sequence = envelope.sequence();

        switch (event) {
            case AccountEvent.AccountOpened e -> {
                if (views.existsById(e.accountId())) {
                    return; // already projected
                }
                views.save(new AccountView(e.accountId(), e.ownerName(), e.openingBalance(), e.currency(), sequence));
            }
            case AccountEvent.MoneyCredited e -> {
                views.findById(e.accountId()).ifPresent(view -> {
                    if (sequence > view.getLastSequence()) {
                        view.applyCredit(e.amount(), sequence);
                        views.save(view);
                    }
                });
            }
            case AccountEvent.MoneyDebited e -> {
                views.findById(e.accountId()).ifPresent(view -> {
                    if (sequence > view.getLastSequence()) {
                        view.applyDebit(e.amount(), sequence);
                        views.save(view);
                    }
                });
            }
        }
        log.info("projected {} seq={} account={}", event.getClass().getSimpleName(), sequence, event.accountId());
    }
}
