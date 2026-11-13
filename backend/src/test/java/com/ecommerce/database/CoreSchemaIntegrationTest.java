package com.ecommerce.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import com.ecommerce.cart.entity.CartEntity;
import com.ecommerce.cart.entity.CartItemEntity;
import com.ecommerce.cart.repository.CartItemRepository;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.order.entity.OrderEntity;
import com.ecommerce.order.entity.OrderItemEntity;
import com.ecommerce.order.repository.OrderItemRepository;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductImageEntity;
import com.ecommerce.product.repository.ProductImageRepository;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CoreSchemaIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductImageRepository productImageRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Test
    void flywayV4CreatedExpectedProductSkuAndAuthSchema() {
        Integer migrationVersion = jdbcTemplate.queryForObject(
                "select max(version::integer) from flyway_schema_history where success = true", Integer.class);

        assertThat(migrationVersion).isEqualTo(7);
        assertThat(tableExists("users")).isTrue();
        assertThat(tableExists("categories")).isTrue();
        assertThat(tableExists("products")).isTrue();
        assertThat(tableExists("product_images")).isTrue();
        assertThat(tableExists("carts")).isTrue();
        assertThat(tableExists("cart_items")).isTrue();
        assertThat(tableExists("orders")).isTrue();
        assertThat(tableExists("order_items")).isTrue();
        assertThat(tableExists("roles")).isTrue();
        assertThat(tableExists("user_roles")).isTrue();
        assertThat(jdbcTemplate.queryForObject("select count(*) from roles", Integer.class)).isEqualTo(2);
    }

    @Test
    @Transactional
    @Rollback
    void persistsCoreRelationsWithoutExposingEntitiesThroughApi() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UserEntity user = new UserEntity();
        user.setEmail("architect-" + suffix + "@example.com");
        user.setDisplayName("Architecture Test");
        userRepository.saveAndFlush(user);

        CategoryEntity category = new CategoryEntity();
        category.setName("Category " + suffix);
        category.setSlug("category-" + suffix);
        categoryRepository.saveAndFlush(category);

        ProductEntity product = new ProductEntity();
        product.setCategory(category);
        product.setName("Product " + suffix);
        product.setSlug("product-" + suffix);
        product.setSku("SKU-" + suffix);
        product.setPrice(new BigDecimal("125000.00"));
        product.setStock(10);
        productRepository.saveAndFlush(product);

        ProductImageEntity image = new ProductImageEntity();
        image.setProduct(product);
        image.setImageUrl("https://example.com/" + suffix + ".jpg");
        productImageRepository.saveAndFlush(image);

        CartEntity cart = new CartEntity();
        cart.setUser(user);
        cartRepository.saveAndFlush(cart);

        CartItemEntity cartItem = new CartItemEntity();
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        cartItemRepository.saveAndFlush(cartItem);

        OrderEntity order = new OrderEntity();
        order.setUser(user);
        order.setSubtotal(new BigDecimal("250000.00"));
        order.setTotalAmount(new BigDecimal("250000.00"));
        orderRepository.saveAndFlush(order);

        OrderItemEntity orderItem = new OrderItemEntity();
        orderItem.setOrder(order);
        orderItem.setProduct(product);
        orderItem.setProductName(product.getName());
        orderItem.setUnitPrice(product.getPrice());
        orderItem.setQuantity(2);
        orderItem.setLineTotal(new BigDecimal("250000.00"));
        orderItemRepository.saveAndFlush(orderItem);

        assertThat(productRepository.findByCategoryId(category.getId())).hasSize(1);
        assertThat(productRepository.findDetailById(product.getId())).isPresent();
        assertThat(productRepository.findLatestByStatusNative("ACTIVE", 100).stream()
                .map(ProductEntity::getId)).contains(product.getId());
        assertThat(productImageRepository.findByProductIdOrderBySortOrderAsc(product.getId())).hasSize(1);
        assertThat(cartItemRepository.findByCartId(cart.getId())).hasSize(1);
        assertThat(orderItemRepository.findByOrderId(order.getId())).hasSize(1);
    }

    @Test
    @Transactional
    @Rollback
    void rejectsDuplicateProductSlug() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        CategoryEntity category = new CategoryEntity();
        category.setName("Unique Category " + suffix);
        category.setSlug("unique-category-" + suffix);
        categoryRepository.saveAndFlush(category);

        ProductEntity first = product(category, "same-slug-" + suffix, "First");
        productRepository.saveAndFlush(first);
        ProductEntity duplicate = product(category, first.getSlug(), "Duplicate");

        assertThatThrownBy(() -> productRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private ProductEntity product(CategoryEntity category, String slug, String name) {
        ProductEntity product = new ProductEntity();
        product.setCategory(category);
        product.setName(name);
        product.setSlug(slug);
        product.setSku("SKU-" + slug);
        product.setPrice(new BigDecimal("10.00"));
        product.setStock(1);
        return product;
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public' and table_name = ?",
                Integer.class, tableName);
        return count != null && count == 1;
    }
}
