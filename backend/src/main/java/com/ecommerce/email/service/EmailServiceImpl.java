package com.ecommerce.email.service;

import com.ecommerce.email.config.EmailProperties;
import com.ecommerce.email.event.OrderConfirmationEvent;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.nio.charset.StandardCharsets;

@Service
public class EmailServiceImpl implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final EmailProperties properties;

    public EmailServiceImpl(JavaMailSender mailSender, SpringTemplateEngine templateEngine, EmailProperties properties) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.properties = properties;
    }

    @Override
    public void sendOrderConfirmation(OrderConfirmationEvent event) {
        if (!properties.isEnabled()) {
            log.debug("Order confirmation email is disabled");
            return;
        }
        try {
            Context context = new Context();
            context.setVariable("recipientEmail", event.recipientEmail());
            context.setVariable("order", event.order());
            String html = templateEngine.process("email/order-confirmation", context);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.getFrom());
            helper.setTo(event.recipientEmail());
            helper.setSubject("Xác nhận đơn hàng #" + event.order().id() + " - NovaCart");
            helper.setText(html, true);
            mailSender.send(message);
        } catch (Exception exception) {
            log.warn("Could not send order confirmation email; order remains committed", exception);
        }
    }
}
