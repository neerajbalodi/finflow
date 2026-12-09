package com.finflow.transfer.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FraudFlag(String transferId, BigDecimal amount, String reason) {
}
