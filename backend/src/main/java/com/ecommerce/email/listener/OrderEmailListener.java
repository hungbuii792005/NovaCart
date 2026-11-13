package com.ecommerce.email.listener;

import com.ecommerce.email.event.OrderConfirmationEvent;
import com.ecommerce.email.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderEmailListener {
    private final EmailService emailService;

    public OrderEmailListener(EmailService emailService) { this.emailService = emailService; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCommitted(OrderConfirmationEvent event) {
        emailService.sendOrderConfirmation(event);
    }
}
