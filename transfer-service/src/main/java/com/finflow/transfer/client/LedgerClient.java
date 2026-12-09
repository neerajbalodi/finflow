package com.finflow.transfer.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class LedgerClient {

    private final RestClient rest;

    public LedgerClient(@Value("${clients.ledger-service.url:http://localhost:8087}") String baseUrl) {
        this.rest = RestClient.create(baseUrl);
    }

    public void record(UUID transferId, UUID debitAccountId, UUID creditAccountId, BigDecimal amount, String currency) {
        PostingRequest body = new PostingRequest(transferId, debitAccountId, creditAccountId, amount, currency);
        try {
            rest.post()
                    .uri("/api/ledger/postings")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new LedgerOperationException(
                    "ledger-service -> " + ex.getStatusCode().value() + " " + ex.getResponseBodyAsString(), ex);
        } catch (Exception ex) {
            throw new LedgerOperationException("ledger-service unreachable: " + ex.getMessage(), ex);
        }
    }
}
