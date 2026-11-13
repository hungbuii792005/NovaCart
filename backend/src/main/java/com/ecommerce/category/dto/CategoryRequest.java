package com.ecommerce.category.dto;

import com.ecommerce.category.entity.CategoryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 140)
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "validation.slug.invalid")
        String slug,
        @Size(max = 500) String description,
        @NotNull CategoryStatus status
) {
}
