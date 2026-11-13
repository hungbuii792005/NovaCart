package com.ecommerce.common.exception;

public class ResourceNotFoundException extends RuntimeException {
    private final String messageKey;

    public ResourceNotFoundException(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
