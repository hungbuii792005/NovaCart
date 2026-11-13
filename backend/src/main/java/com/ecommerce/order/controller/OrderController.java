package com.ecommerce.order.controller;

import com.ecommerce.auth.security.UserPrincipal;
import com.ecommerce.common.api.ApiResponse;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.service.OrderService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<List<OrderResponse>> findMine(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success("Orders retrieved", orderService.findMine(principal.getUsername()));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> findMineById(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success("Order retrieved", orderService.findMineById(principal.getUsername(), id));
    }
}
