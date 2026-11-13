package com.ecommerce.order.service;

import java.math.BigDecimal;
import java.util.List;

import com.ecommerce.cart.entity.CartEntity;
import com.ecommerce.cart.entity.CartItemEntity;
import com.ecommerce.cart.repository.CartItemRepository;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.email.event.OrderConfirmationEvent;
import com.ecommerce.messaging.event.OrderCreatedDomainEvent;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.order.dto.CheckoutRequest;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.OrderEntity;
import com.ecommerce.order.entity.OrderItemEntity;
import com.ecommerce.order.repository.OrderItemRepository;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.user.entity.AddressEntity;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.AddressRepository;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutServiceImpl implements CheckoutService {
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;

    public CheckoutServiceImpl(UserRepository userRepository, AddressRepository addressRepository, CartRepository cartRepository,
                               CartItemRepository cartItemRepository, ProductRepository productRepository,
                               OrderRepository orderRepository, OrderItemRepository orderItemRepository, OrderMapper orderMapper,
                               ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderMapper = orderMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public OrderResponse checkout(String email, CheckoutRequest request) {
        UserEntity user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("resource.notFound"));
        String checkoutKey = request.idempotencyKey().trim();
        var existing = orderRepository.findByUserIdAndCheckoutKey(user.getId(), checkoutKey);
        if (existing.isPresent()) {
            return response(existing.get());
        }
        AddressEntity address = addressRepository.findByIdAndUserId(request.addressId(), user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("address.notFound"));
        CartEntity cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BusinessException("cart.empty"));
        List<CartItemEntity> cartItems = cartItemRepository.findByCartId(cart.getId());
        if (cartItems.isEmpty()) {
            throw new BusinessException("cart.empty");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItemEntity cartItem : cartItems) {
            ProductEntity product = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("product.notFound"));
            if (product.getStatus() != ProductStatus.ACTIVE) {
                throw new BusinessException("cart.productNotAvailable");
            }
            int updated = productRepository.decrementStockIfAvailable(product.getId(), cartItem.getQuantity());
            if (updated != 1) {
                throw new BusinessException("checkout.stockUnavailable");
            }
            subtotal = subtotal.add(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }

        OrderEntity order = new OrderEntity();
        order.setUser(user);
        order.setCheckoutKey(checkoutKey);
        order.setPaymentMethod(request.paymentMethod());
        order.setSubtotal(subtotal);
        order.setTotalAmount(subtotal);
        order.setShippingRecipient(address.getRecipient());
        order.setShippingPhone(address.getPhone());
        order.setShippingAddress(address.getAddressLine());
        orderRepository.saveAndFlush(order);

        for (CartItemEntity cartItem : cartItems) {
            ProductEntity product = productRepository.findById(cartItem.getProduct().getId()).orElseThrow();
            OrderItemEntity item = new OrderItemEntity();
            item.setOrder(order);
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(cartItem.getQuantity());
            item.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
            orderItemRepository.save(item);
        }
        cartItemRepository.deleteByCartId(cart.getId());
        try {
            orderItemRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("checkout.idempotencyConflict");
        }
        OrderResponse orderResponse = response(order);
        eventPublisher.publishEvent(new OrderConfirmationEvent(user.getEmail(), orderResponse));
        eventPublisher.publishEvent(new OrderCreatedDomainEvent(order.getId()));
        return orderResponse;
    }

    private OrderResponse response(OrderEntity order) {
        return orderMapper.toResponse(order, orderItemRepository.findByOrderId(order.getId()));
    }
}
