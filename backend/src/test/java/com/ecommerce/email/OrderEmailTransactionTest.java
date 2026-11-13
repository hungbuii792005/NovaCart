package com.ecommerce.email;

import com.ecommerce.email.event.OrderConfirmationEvent;
import com.ecommerce.email.service.EmailService;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.entity.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

@SpringBootTest
@TestPropertySource(properties = "app.security.jwt.secret=test-only-secret-with-at-least-32-characters")
class OrderEmailTransactionTest {
    @Autowired private ApplicationEventPublisher publisher;
    @Autowired private PlatformTransactionManager transactionManager;
    @MockBean private EmailService emailService;

    @Test
    void sendsOnlyAfterTransactionCommit() {
        OrderConfirmationEvent event = new OrderConfirmationEvent("commit@example.test", order());
        new TransactionTemplate(transactionManager).execute(status -> { publisher.publishEvent(event); return null; });
        verify(emailService, timeout(1000)).sendOrderConfirmation(event);
    }

    @Test
    void doesNotSendWhenTransactionRollsBack() {
        OrderConfirmationEvent event = new OrderConfirmationEvent("rollback@example.test", order());
        new TransactionTemplate(transactionManager).execute(status -> { publisher.publishEvent(event); status.setRollbackOnly(); return null; });
        verifyNoInteractions(emailService);
    }

    private OrderResponse order() { return new OrderResponse(50L, OrderStatus.PENDING, PaymentMethod.COD, new BigDecimal("10.00"), new BigDecimal("10.00"), "Test", "0900000000", "Test", "key", Instant.now(), List.of()); }
}
