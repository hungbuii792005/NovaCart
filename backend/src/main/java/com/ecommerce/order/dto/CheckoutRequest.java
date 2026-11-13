package com.ecommerce.order.dto;

import com.ecommerce.order.entity.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(
        @NotNull Long addressId,
        @NotNull PaymentMethod paymentMethod,
        @NotBlank @Size(max = 100) String idempotencyKey
) {
}
