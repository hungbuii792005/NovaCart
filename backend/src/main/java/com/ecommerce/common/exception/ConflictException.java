package com.ecommerce.common.exception;

public class ConflictException extends RuntimeException {
    private final String messageKey;

    public ConflictException(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
