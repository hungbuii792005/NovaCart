package com.ecommerce.email;

import com.ecommerce.email.event.OrderConfirmationEvent;
import com.ecommerce.email.service.EmailService;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.entity.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = {"app.email.enabled=true", "app.email.from=no-reply@ecommerce.local", "spring.mail.host=localhost", "spring.mail.port=1025", "spring.mail.properties.mail.smtp.auth=false", "spring.mail.properties.mail.smtp.starttls.enable=false"})
@EnabledIfEnvironmentVariable(named = "RUN_SMTP_INTEGRATION", matches = "true")
class EmailSmtpIntegrationTest {
    @Autowired private EmailService emailService;

    @Test
    void sendsMessageToMailpit() throws Exception {
        String recipient = "smtp-test-" + System.nanoTime() + "@example.test";
        emailService.sendOrderConfirmation(new OrderConfirmationEvent(recipient, order()));
        HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:8025/api/v1/messages")).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() == 200 && response.body().contains(recipient));
    }

    private OrderResponse order() { return new OrderResponse(99L, OrderStatus.PENDING, PaymentMethod.COD, new BigDecimal("10.00"), new BigDecimal("10.00"), "SMTP Test", "0900000000", "Mailpit street", "smtp-key", Instant.now(), List.of()); }
}
