package com.ecommerce.search;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import com.ecommerce.category.entity.CategoryEntity;
import com.ecommerce.category.entity.CategoryStatus;
import com.ecommerce.category.repository.CategoryRepository;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductSearchIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private ProductRepository productRepository;

    private CategoryEntity category;
    private String token;

    @BeforeEach
    void setUpProducts() {
        token = UUID.randomUUID().toString().replace("-", "");
        category = new CategoryEntity();
        category.setName("Search Category " + token);
        category.setSlug("search-category-" + token);
        category.setStatus(CategoryStatus.ACTIVE);
        categoryRepository.saveAndFlush(category);
        save("SearchAlpha " + token, "SKU-ALPHA-" + token, new BigDecimal("100.00"), ProductStatus.ACTIVE, category);
        save("SearchBeta " + token, "SKU-BETA-" + token, new BigDecimal("200.00"), ProductStatus.ACTIVE, category);
        save("HiddenAlpha " + token, "SKU-HIDDEN-" + token, new BigDecimal("150.00"), ProductStatus.INACTIVE, category);
    }

    @Test
    void searchesCaseInsensitiveByNameAndSku() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "  sEaRcHaLpHa " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void combinesKeywordCategoryAndPriceRange() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "Search")
                        .param("categoryId", category.getId().toString())
                        .param("minPrice", "90")
                        .param("maxPrice", "110"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].price").value(100.0));
    }

    @Test
    void filtersByCategorySlugAndExcludesInactiveByDefault() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "Alpha")
                        .param("categorySlug", category.getSlug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].status").value("ACTIVE"));
    }

    @Test
    void validatesRangeCategoryAndStatus() throws Exception {
        mockMvc.perform(get("/api/v1/products").param("minPrice", "201").param("maxPrice", "100"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
        mockMvc.perform(get("/api/v1/products").param("minPrice", "-1"))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(get("/api/v1/products").param("categoryId", "999999999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/products").param("status", "INACTIVE"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void keepsPaginationAndPriceSortingStable() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("categorySlug", category.getSlug())
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "price,ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.content[0].price").value(100.0));
    }

    @Test
    void treatsSqlLikeInputAsAValue() throws Exception {
        mockMvc.perform(get("/api/v1/products").param("keyword", "' OR 1=1 --"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    private void save(String name, String sku, BigDecimal price, ProductStatus status, CategoryEntity category) {
        ProductEntity product = new ProductEntity();
        product.setCategory(category);
        product.setName(name);
        product.setSlug(sku.toLowerCase());
        product.setSku(sku);
        product.setDescription("Search test");
        product.setPrice(price);
        product.setStock(10);
        product.setStatus(status);
        productRepository.saveAndFlush(product);
    }
}
