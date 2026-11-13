package com.ecommerce.admin.dto;

import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderStatus;
import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(long productCount, long customerCount, long orderCount,
                                BigDecimal revenue, List<StatusCount> orderStatuses,
                                List<OrderResponse> recentOrders) {
    public record StatusCount(OrderStatus status, long count) { }
}
