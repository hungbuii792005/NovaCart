package com.ecommerce.common.validation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "DTO mẫu minh họa Jakarta Bean Validation cho Phase 2")
public record SampleRequest(
        @NotBlank(message = "validation.name.required")
        @Size(min = 2, max = 100, message = "validation.name.size")
        String name,
        @NotBlank(message = "validation.email.required")
        @Email(message = "validation.email.invalid")
        String email,
        @NotNull(message = "validation.status.required")
        @ValidEnum(enumClass = SampleStatus.class)
        String status,
        @Valid
        SampleContact contact
) {
    public record SampleContact(
            @NotBlank(message = "validation.phone.required")
            @Size(min = 9, max = 20, message = "validation.phone.size")
            String phone
    ) {
    }
}
