package com.ecommerce.email.event;

import com.ecommerce.order.dto.OrderResponse;

public record OrderConfirmationEvent(String recipientEmail, OrderResponse order) { }
