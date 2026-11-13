package com.ecommerce.admin.service;

import com.ecommerce.admin.dto.AdminUserResponse;
import com.ecommerce.admin.dto.DashboardResponse;
import com.ecommerce.admin.dto.OrderStatusRequest;
import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderEntity;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.order.repository.OrderItemRepository;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;
import java.util.Set;

@Service
public class AdminServiceImpl implements AdminService {
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;

    public AdminServiceImpl(ProductRepository productRepository, OrderRepository orderRepository,
                            OrderItemRepository orderItemRepository, UserRepository userRepository,
                            OrderMapper orderMapper) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        var statuses = Arrays.stream(OrderStatus.values())
                .map(status -> new DashboardResponse.StatusCount(status, orderRepository.countByStatus(status)))
                .toList();
        var recent = orderRepository.findTop10ByOrderByCreatedAtDesc().stream().map(this::response).toList();
        return new DashboardResponse(productRepository.count(), userRepository.countDistinctByRoles_Name("CUSTOMER"),
                orderRepository.count(), orderRepository.sumRevenueExcluding(OrderStatus.CANCELLED), statuses, recent);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> orders(OrderStatus status, int page, int size) {
        Pageable pageable = pageRequest(page, size);
        var result = status == null ? orderRepository.findAllByOrderByCreatedAtDesc(pageable)
                : orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        return new PageResponse<>(result.getContent().stream().map(this::response).toList(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), result.getSort().stream()
                .map(order -> order.getProperty() + "," + order.getDirection()).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse order(Long id) {
        return response(orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("order.notFound")));
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatusRequest request) {
        OrderEntity order = orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("order.notFound"));
        if (!allowed(order.getStatus(), request.status())) throw new BusinessException("business.error");
        order.setStatus(request.status());
        return response(order);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> users(String keyword, int page, int size) {
        Pageable pageable = pageRequest(page, size);
        String search = keyword == null ? "" : keyword.trim();
        var result = userRepository.findByEmailContainingIgnoreCaseOrDisplayNameContainingIgnoreCase(search, search, pageable);
        return new PageResponse<>(result.getContent().stream().map(this::userResponse).toList(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), result.getSort().stream()
                .map(order -> order.getProperty() + "," + order.getDirection()).toList());
    }

    private OrderResponse response(OrderEntity order) { return orderMapper.toResponse(order, orderItemRepository.findByOrderId(order.getId())); }
    private AdminUserResponse userResponse(UserEntity user) { return new AdminUserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getStatus(),
            user.getRoles().stream().map(role -> role.getName()).collect(java.util.stream.Collectors.toUnmodifiableSet()), user.getCreatedAt(), user.getUpdatedAt()); }
    private Pageable pageRequest(int page, int size) { if (page < 0 || size < 1 || size > 100) throw new BusinessException("pagination.invalid"); return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.ASC, "id"))); }
    private boolean allowed(OrderStatus current, OrderStatus next) { return switch (current) {
        case PENDING -> next == OrderStatus.CONFIRMED || next == OrderStatus.CANCELLED;
        case CONFIRMED -> next == OrderStatus.SHIPPED || next == OrderStatus.CANCELLED;
        case SHIPPED -> next == OrderStatus.COMPLETED;
        case COMPLETED, CANCELLED -> false;
    }; }
}
