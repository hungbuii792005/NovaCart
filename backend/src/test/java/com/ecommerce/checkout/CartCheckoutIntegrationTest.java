package com.ecommerce.checkout;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.ecommerce.auth.security.JwtService;
import com.ecommerce.auth.security.UserPrincipal;
import com.ecommerce.cart.entity.CartEntity;
import com.ecommerce.cart.entity.CartItemEntity;
import com.ecommerce.cart.repository.CartItemRepository;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.category.entity.CategoryStatus;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.order.entity.PaymentMethod;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.user.entity.AddressEntity;
import com.ecommerce.user.entity.RoleEntity;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.AddressRepository;
import com.ecommerce.user.repository.RoleRepository;
import com.ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.test.context.TestPropertySource(properties = "app.security.jwt.secret=test-only-secret-with-at-least-32-characters")
class CartCheckoutIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private CartRepository cartRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private org.springframework.transaction.PlatformTransactionManager transactionManager;

    private UserEntity user;
    private ProductEntity product;
    private AddressEntity address;
    private String token;

    @BeforeEach
    void setUpFixture() {
        String key = UUID.randomUUID().toString().replace("-", "");
        user = user("cart-" + key + "@example.com");
        CategoryEntity category = new CategoryEntity();
        category.setName("Cart Category " + key);
        category.setSlug("cart-category-" + key);
        category.setStatus(CategoryStatus.ACTIVE);
        categoryRepository.saveAndFlush(category);

        product = new ProductEntity();
        product.setCategory(category);
        product.setName("Cart Product " + key);
        product.setSlug("cart-product-" + key);
        product.setSku("CART-SKU-" + key);
        product.setPrice(new BigDecimal("10.00"));
        product.setStock(5);
        product.setStatus(ProductStatus.ACTIVE);
        productRepository.saveAndFlush(product);

        address = new AddressEntity();
        address.setUser(user);
        address.setRecipient("Cart Test");
        address.setPhone("0123456789");
        address.setAddressLine("1 Test Street");
        addressRepository.saveAndFlush(address);
        token = jwtService.generateToken(new UserPrincipal(user));
    }

    @Test
    void supportsCartAddUpdateRemoveAndValidation() throws Exception {
        mockMvc.perform(get("/api/v1/cart")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/cart").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
        String body = "{\"productId\":" + product.getId() + ",\"quantity\":2}";
        String response = mockMvc.perform(post("/api/v1/cart/items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.totalAmount").value(20.00))
                .andReturn().getResponse().getContentAsString();
        Number itemId = com.jayway.jsonpath.JsonPath.read(response, "$.data.items[0].id");

        mockMvc.perform(put("/api/v1/cart/items/" + itemId.longValue()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalAmount").value(30.00));
        mockMvc.perform(delete("/api/v1/cart/items/" + itemId.longValue()).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/cart/items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":" + product.getId() + ",\"quantity\":0}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/cart/items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":999999999,\"quantity\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void checkoutUsesServerPriceSnapshotClearsCartAndIsIdempotent() throws Exception {
        addToCart(2);
        product.setPrice(new BigDecimal("12.50"));
        productRepository.saveAndFlush(product);
        String request = checkoutJson("checkout-" + UUID.randomUUID());
        String response = mockMvc.perform(post("/api/v1/checkout").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmount").value(25.00))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(12.50))
                .andReturn().getResponse().getContentAsString();
        Number orderId = com.jayway.jsonpath.JsonPath.read(response, "$.data.id");

        mockMvc.perform(post("/api/v1/checkout").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.id").value(orderId.intValue()));
        mockMvc.perform(get("/api/v1/cart").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());
        mockMvc.perform(get("/api/v1/orders").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(orderId.intValue()));
        mockMvc.perform(get("/api/v1/orders/" + orderId.longValue()).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        if (productRepository.findById(product.getId()).orElseThrow().getStock() != 3) {
            throw new AssertionError("Stock was not decremented exactly once");
        }
    }

    @Test
    void checkoutRollsBackWhenStockBecomesUnavailable() throws Exception {
        addToCart(2);
        product.setStock(1);
        productRepository.saveAndFlush(product);
        long ordersBefore = orderRepository.count();
        mockMvc.perform(post("/api/v1/checkout").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(checkoutJson("rollback-" + UUID.randomUUID())))
                .andExpect(status().isUnprocessableEntity());
        if (orderRepository.count() != ordersBefore) {
            throw new AssertionError("Failed checkout created an order");
        }
        mockMvc.perform(get("/api/v1/cart").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].quantity").value(2));
    }

    @Test
    void protectsCartAndOrderOwnership() throws Exception {
        addToCart(1);
        Number itemId = cartItemRepository.findByCartId(cartRepository.findByUserId(user.getId()).orElseThrow().getId())
                .stream().findFirst().orElseThrow().getId();
        UserEntity other = user("other-" + UUID.randomUUID() + "@example.com");
        String otherToken = jwtService.generateToken(new UserPrincipal(other));
        mockMvc.perform(delete("/api/v1/cart/items/" + itemId.longValue()).header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/orders/999999999").header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void atomicStockUpdatePreventsOverselling() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        Future<Integer> first = executor.submit(() -> atomicDecrement(template, start));
        Future<Integer> second = executor.submit(() -> atomicDecrement(template, start));
        start.countDown();
        int updated = first.get() + second.get();
        executor.shutdownNow();
        if (updated != 1) {
            throw new AssertionError("Exactly one concurrent stock decrement should succeed");
        }
    }

    private int atomicDecrement(TransactionTemplate template, CountDownLatch start) throws Exception {
        start.await();
        return template.execute(status -> productRepository.decrementStockIfAvailable(product.getId(), 5));
    }

    private void addToCart(int quantity) throws Exception {
        mockMvc.perform(post("/api/v1/cart/items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":" + quantity + "}"))
                .andExpect(status().isCreated());
    }

    private UserEntity user(String email) {
        UserEntity entity = new UserEntity();
        entity.setEmail(email);
        entity.setDisplayName("Cart User");
        entity.setPasswordHash(passwordEncoder.encode("Password123!"));
        RoleEntity role = roleRepository.findByName("CUSTOMER").orElseThrow();
        entity.setRoles(Set.of(role));
        return userRepository.saveAndFlush(entity);
    }

    private String checkoutJson(String key) {
        return "{\"addressId\":" + address.getId() + ",\"paymentMethod\":\"COD\",\"idempotencyKey\":\"" + key + "\"}";
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
