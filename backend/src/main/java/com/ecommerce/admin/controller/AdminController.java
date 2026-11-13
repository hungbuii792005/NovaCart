package com.ecommerce.admin.controller;

import com.ecommerce.admin.dto.AdminUserResponse;
import com.ecommerce.admin.dto.DashboardResponse;
import com.ecommerce.admin.dto.OrderStatusRequest;
import com.ecommerce.admin.service.AdminService;
import com.ecommerce.common.api.ApiResponse;
import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService;
    public AdminController(AdminService adminService) { this.adminService = adminService; }

    @GetMapping("/dashboard")
    public ApiResponse<DashboardResponse> dashboard() { return ApiResponse.success("Admin dashboard retrieved", adminService.dashboard()); }

    @GetMapping("/orders")
    public ApiResponse<PageResponse<OrderResponse>> orders(@RequestParam(required = false) OrderStatus status,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success("Admin orders retrieved", adminService.orders(status, page, size));
    }

    @GetMapping("/orders/{id}")
    public ApiResponse<OrderResponse> order(@PathVariable Long id) { return ApiResponse.success("Admin order retrieved", adminService.order(id)); }

    @PatchMapping("/orders/{id}/status")
    public ApiResponse<OrderResponse> updateStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
        return ApiResponse.success("Order status updated", adminService.updateOrderStatus(id, request));
    }

    @GetMapping("/users")
    public ApiResponse<PageResponse<AdminUserResponse>> users(@RequestParam(required = false) String keyword,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success("Admin users retrieved", adminService.users(keyword, page, size));
    }
}
