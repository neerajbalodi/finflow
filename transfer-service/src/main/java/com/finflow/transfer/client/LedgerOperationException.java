package com.finflow.transfer.client;

public class LedgerOperationException extends RuntimeException {
    public LedgerOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
