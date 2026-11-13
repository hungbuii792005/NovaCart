package com.ecommerce.email;

import com.ecommerce.email.config.EmailProperties;
import com.ecommerce.email.event.OrderConfirmationEvent;
import com.ecommerce.email.service.EmailServiceImpl;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.entity.PaymentMethod;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.math.BigDecimal;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {
    @Mock private JavaMailSender mailSender;
    @Mock private SpringTemplateEngine templateEngine;

    @Test
    void sendsHtmlOrderConfirmation() throws Exception {
        when(templateEngine.process(eq("email/order-confirmation"), any())).thenReturn("<html>order</html>");
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        EmailServiceImpl service = new EmailServiceImpl(mailSender, templateEngine, properties(true));
        service.sendOrderConfirmation(new OrderConfirmationEvent("customer@example.test", order()));
        verify(mailSender).send(message);
        verify(templateEngine).process(eq("email/order-confirmation"), any());
    }

    @Test
    void smtpFailureDoesNotEscapeEmailService() {
        when(templateEngine.process(anyString(), any())).thenReturn("<html>order</html>");
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("SMTP unavailable")).when(mailSender).send(any(MimeMessage.class));
        EmailServiceImpl service = new EmailServiceImpl(mailSender, templateEngine, properties(true));
        assertDoesNotThrow(() -> service.sendOrderConfirmation(new OrderConfirmationEvent("customer@example.test", order())));
    }

    @Test
    void disabledEmailDoesNotSend() {
        new EmailServiceImpl(mailSender, templateEngine, properties(false)).sendOrderConfirmation(new OrderConfirmationEvent("customer@example.test", order()));
        verifyNoInteractions(mailSender, templateEngine);
    }

    private EmailProperties properties(boolean enabled) { EmailProperties p = new EmailProperties(); p.setEnabled(enabled); p.setFrom("no-reply@example.test"); return p; }
    private OrderResponse order() { return new OrderResponse(10L, OrderStatus.PENDING, PaymentMethod.COD, new BigDecimal("12.00"), new BigDecimal("12.00"), "Customer", "0900000000", "Test street", "key", java.time.Instant.now(), List.of(new OrderResponse.OrderItemResponse(1L, 2L, "Book", new BigDecimal("12.00"), 1, new BigDecimal("12.00")))); }
}
