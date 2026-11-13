package com.ecommerce.order.mapper;

import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderEntity;
import com.ecommerce.order.entity.OrderItemEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {
    public OrderResponse toResponse(OrderEntity order, List<OrderItemEntity> items) {
        return new OrderResponse(order.getId(), order.getStatus(), order.getPaymentMethod(), order.getSubtotal(),
                order.getTotalAmount(), order.getShippingRecipient(), order.getShippingPhone(), order.getShippingAddress(),
                order.getCheckoutKey(), order.getCreatedAt(), items.stream()
                .map(item -> new OrderResponse.OrderItemResponse(item.getId(),
                        item.getProduct() == null ? null : item.getProduct().getId(), item.getProductName(),
                        item.getUnitPrice(), item.getQuantity(), item.getLineTotal()))
                .toList());
    }
}
