package com.ecommerce.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @Size(max = 80) String label,
        @NotBlank @Size(max = 120) String recipient,
        @NotBlank @Size(max = 30) String phone,
        @NotBlank @Size(max = 2000) String addressLine,
        boolean defaultAddress
) {
}
