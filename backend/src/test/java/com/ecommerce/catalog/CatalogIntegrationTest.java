package com.ecommerce.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.UUID;

import com.ecommerce.auth.security.JwtService;
import com.ecommerce.auth.security.UserPrincipal;
import com.ecommerce.user.entity.RoleEntity;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.RoleRepository;
import com.ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.security.jwt.secret=test-only-secret-with-at-least-32-characters",
        "app.security.jwt.access-token-expiration-seconds=900"
})
class CatalogIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String customerToken;

    @BeforeEach
    void setUpUsers() throws Exception {
        adminToken = token("admin-" + UUID.randomUUID() + "@example.com", "ADMIN");
        customerToken = token("customer-" + UUID.randomUUID() + "@example.com", "CUSTOMER");
    }

    @Test
    void publicCanReadAndOnlyAdminCanWrite() throws Exception {
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON).content(categoryJson("Public Blocked")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/categories").header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON).content(categoryJson("Customer Blocked")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/categories").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(categoryJson("Books")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("books"));
    }

    @Test
    void supportsProductCrudPaginationAndCategoryDeleteProtection() throws Exception {
        String categoryResponse = mockMvc.perform(post("/api/v1/categories").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(categoryJson("Devices")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number categoryIdValue = com.jayway.jsonpath.JsonPath.read(categoryResponse, "$.data.id");
        Long categoryId = categoryIdValue.longValue();

        String productResponse = mockMvc.perform(post("/api/v1/products").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(productJson(categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sku").value("SKU-DEVICE-1"))
                .andReturn().getResponse().getContentAsString();
        Number productIdValue = com.jayway.jsonpath.JsonPath.read(productResponse, "$.data.id");
        Long productId = productIdValue.longValue();

        mockMvc.perform(get("/api/v1/products?page=0&size=10&sort=name,DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(get("/api/v1/products?sort=password,DESC"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        String updateJson = productJson(categoryId)
                .replace("Device", "Updated Device")
                .replace("SKU-DEVICE-1", "SKU-DEVICE-2")
                .replace("device-" + categoryId, "updated-device-" + categoryId);
        mockMvc.perform(put("/api/v1/products/" + productId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(updateJson))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/categories/" + categoryId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/v1/products/" + productId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/products/" + productId)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsProductValidation() throws Exception {
        mockMvc.perform(post("/api/v1/products").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryId\":1,\"name\":\"Bad\",\"slug\":\"bad\",\"sku\":\"SKU-BAD\",\"price\":-1,\"stock\":-1,\"status\":\"ACTIVE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private String token(String email, String roleName) {
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setDisplayName(roleName + " Fixture");
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        RoleEntity role = roleRepository.findByName(roleName).orElseThrow();
        user.setRoles(Set.of(role));
        userRepository.saveAndFlush(user);
        return jwtService.generateToken(new UserPrincipal(user));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String categoryJson(String name) {
        return "{\"name\":\"" + name + "\",\"slug\":\"" + name.toLowerCase().replace(' ', '-') + "\",\"status\":\"ACTIVE\"}";
    }

    private String productJson(Long categoryId) {
        return "{\"categoryId\":" + categoryId + ",\"name\":\"Device\",\"slug\":\"device-" + categoryId + "\",\"sku\":\"SKU-DEVICE-1\",\"description\":\"Demo device\",\"price\":\"125000.00\",\"stock\":10,\"status\":\"ACTIVE\",\"images\":[{\"imageUrl\":\"https://example.com/device.jpg\",\"sortOrder\":0}]}";
    }
}
