package com.ecommerce.auth.dto;

import java.util.Set;

public record UserProfileResponse(
        Long id,
        String email,
        String displayName,
        String status,
        Set<String> roles
) {
}
