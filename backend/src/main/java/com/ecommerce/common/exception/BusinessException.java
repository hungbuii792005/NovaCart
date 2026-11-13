package com.ecommerce.common.exception;

public class BusinessException extends RuntimeException {
    private final String messageKey;

    public BusinessException(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
