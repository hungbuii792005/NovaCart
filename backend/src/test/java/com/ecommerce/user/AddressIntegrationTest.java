package com.ecommerce.user;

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
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.test.context.TestPropertySource(properties = "app.security.jwt.secret=test-only-secret-with-at-least-32-characters")
class AddressIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private String token;
    private String otherToken;

    @BeforeEach
    void setUpUsers() {
        token = token(user("address-" + UUID.randomUUID() + "@example.com"));
        otherToken = token(user("address-other-" + UUID.randomUUID() + "@example.com"));
    }

    @Test
    void supportsAddressCrudForCurrentUser() throws Exception {
        mockMvc.perform(get("/api/v1/addresses").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        String response = mockMvc.perform(post("/api/v1/addresses").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(addressJson(true)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.defaultAddress").value(true))
                .andReturn().getResponse().getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(response, "$.data.id");
        mockMvc.perform(put("/api/v1/addresses/" + id.longValue()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(addressJson(false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.recipient").value("Updated Recipient"));
        mockMvc.perform(delete("/api/v1/addresses/" + id.longValue()).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
    }

    @Test
    void protectsAddressOwnershipAndValidation() throws Exception {
        String response = mockMvc.perform(post("/api/v1/addresses").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(addressJson(true)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(response, "$.data.id");
        mockMvc.perform(put("/api/v1/addresses/" + id.longValue()).header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON).content(addressJson(false)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/addresses/" + id.longValue()).header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/addresses").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"\",\"phone\":\"\",\"addressLine\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresJwt() throws Exception {
        mockMvc.perform(get("/api/v1/addresses")).andExpect(status().isUnauthorized());
    }

    private UserEntity user(String email) {
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setDisplayName("Address User");
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        RoleEntity role = roleRepository.findByName("CUSTOMER").orElseThrow();
        user.setRoles(Set.of(role));
        return userRepository.saveAndFlush(user);
    }

    private String token(UserEntity user) {
        return jwtService.generateToken(new UserPrincipal(user));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String addressJson(boolean defaultAddress) {
        return "{\"label\":\"Home\",\"recipient\":\"" + (defaultAddress ? "Recipient" : "Updated Recipient")
                + "\",\"phone\":\"0123456789\",\"addressLine\":\"1 Test Street\",\"defaultAddress\":" + defaultAddress + "}";
    }
}
