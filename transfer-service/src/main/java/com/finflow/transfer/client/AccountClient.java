package com.finflow.transfer.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Talks to account-service over its REST commands. A non-2xx response is turned
 * into an AccountOperationException so the saga can decide whether to compensate.
 */
@Component
public class AccountClient {

    private final RestClient rest;

    public AccountClient(@Value("${clients.account-service.url:http://localhost:8081}") String baseUrl) {
        this.rest = RestClient.create(baseUrl);
    }

    public void debit(UUID accountId, BigDecimal amount) {
        post("/api/accounts/" + accountId + "/debit", amount);
    }

    public void credit(UUID accountId, BigDecimal amount) {
        post("/api/accounts/" + accountId + "/credit", amount);
    }

    private void post(String path, BigDecimal amount) {
        try {
            rest.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("amount", amount))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new AccountOperationException(
                    "account-service " + path + " -> " + ex.getStatusCode().value() + " " + ex.getResponseBodyAsString(), ex);
        } catch (Exception ex) {
            throw new AccountOperationException("account-service " + path + " unreachable: " + ex.getMessage(), ex);
        }
    }
}
