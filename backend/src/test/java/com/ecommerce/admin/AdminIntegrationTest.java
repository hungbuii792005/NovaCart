package com.ecommerce.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.auth.security.JwtService;
import com.ecommerce.auth.security.UserPrincipal;
import com.ecommerce.order.entity.OrderEntity;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.user.entity.RoleEntity;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.RoleRepository;
import com.ecommerce.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.security.jwt.secret=test-only-secret-with-at-least-32-characters")
class AdminIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private JwtService jwtService;
    private String adminToken;
    private String customerToken;
    private OrderEntity order;

    @BeforeEach
    void setUp() {
        RoleEntity adminRole = roleRepository.findByName("ADMIN").orElseThrow();
        RoleEntity customerRole = roleRepository.findByName("CUSTOMER").orElseThrow();
        UserEntity admin = user("admin-" + UUID.randomUUID() + "@example.com", Set.of(adminRole));
        UserEntity customer = user("customer-" + UUID.randomUUID() + "@example.com", Set.of(customerRole));
        adminToken = jwtService.generateToken(new UserPrincipal(admin));
        customerToken = jwtService.generateToken(new UserPrincipal(customer));
        order = new OrderEntity();
        order.setUser(customer);
        order.setStatus(OrderStatus.PENDING);
        order.setSubtotal(new BigDecimal("20.00"));
        order.setTotalAmount(new BigDecimal("20.00"));
        orderRepository.saveAndFlush(order);
    }

    @Test
    void onlyAdminCanReadDashboardUsersAndAdminProducts() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.productCount").isNumber());
        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isArray());
        mockMvc.perform(get("/api/v1/admin/products").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void adminCanTransitionOrderButCannotSkipState() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/orders/{id}/status", order.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        mockMvc.perform(patch("/api/v1/admin/orders/{id}/status", order.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    private UserEntity user(String email, Set<RoleEntity> roles) {
        UserEntity entity = new UserEntity(); entity.setEmail(email); entity.setDisplayName("Admin test user"); entity.setRoles(roles);
        return userRepository.saveAndFlush(entity);
    }
}
