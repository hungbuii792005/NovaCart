package com.ecommerce.order.service;

import com.ecommerce.order.dto.OrderResponse;

import java.util.List;

public interface OrderService {
    List<OrderResponse> findMine(String email);

    OrderResponse findMineById(String email, Long orderId);
}
