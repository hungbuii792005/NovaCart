package com.ecommerce.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductImageRequest(
        @NotBlank
        @Size(max = 2048)
        @Pattern(regexp = "^(?:https?://\\S+|/products/(?:[A-Za-z0-9][A-Za-z0-9._-]*/)*[A-Za-z0-9][A-Za-z0-9._-]*)$",
                message = "validation.imageUrl.invalid")
        String imageUrl,
        @Size(max = 255) String altText,
        @Min(0) Integer sortOrder
) {
}
