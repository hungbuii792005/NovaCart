package com.ecommerce.common.exception;

public class UnauthorizedException extends RuntimeException {
    private final String messageKey;

    public UnauthorizedException(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
