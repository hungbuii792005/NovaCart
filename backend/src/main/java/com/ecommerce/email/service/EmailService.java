package com.ecommerce.email.service;

import com.ecommerce.email.event.OrderConfirmationEvent;

public interface EmailService {
    void sendOrderConfirmation(OrderConfirmationEvent event);
}
