package com.ecommerce.admin.service;

import com.ecommerce.admin.dto.AdminUserResponse;
import com.ecommerce.admin.dto.DashboardResponse;
import com.ecommerce.admin.dto.OrderStatusRequest;
import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderStatus;

public interface AdminService {
    DashboardResponse dashboard();
    PageResponse<OrderResponse> orders(OrderStatus status, int page, int size);
    OrderResponse order(Long id);
    OrderResponse updateOrderStatus(Long id, OrderStatusRequest request);
    PageResponse<AdminUserResponse> users(String keyword, int page, int size);
}
