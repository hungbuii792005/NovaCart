package com.ecommerce.product.dto;

import com.ecommerce.product.entity.ProductStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 180) String name,
        @NotBlank @Size(max = 200)
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "validation.slug.invalid")
        String slug,
        @NotBlank @Size(max = 80) String sku,
        @Size(max = 10000) String description,
        @NotNull @DecimalMin(value = "0.00", message = "validation.price.nonNegative") BigDecimal price,
        @NotNull @Min(value = 0, message = "validation.stock.nonNegative") Integer stock,
        @NotNull ProductStatus status,
        @Valid List<ProductImageRequest> images
) {
}
