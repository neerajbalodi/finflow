package com.finflow.transfer.client;

public class AccountOperationException extends RuntimeException {
    public AccountOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
