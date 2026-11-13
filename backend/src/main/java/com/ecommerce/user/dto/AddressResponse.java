package com.ecommerce.user.dto;

public record AddressResponse(
        Long id,
        String label,
        String recipient,
        String phone,
        String addressLine,
        boolean defaultAddress
) {
}
