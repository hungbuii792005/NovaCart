package com.ecommerce.admin.dto;

import com.ecommerce.user.entity.UserStatus;
import java.time.Instant;
import java.util.Set;

public record AdminUserResponse(Long id, String email, String displayName, UserStatus status,
                                Set<String> roles, Instant createdAt, Instant updatedAt) { }
