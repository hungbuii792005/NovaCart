package com.ecommerce.common.validation;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/foundation")
public class ValidationSampleController {
    @Operation(summary = "Validation sample", description = "Endpoint nền tảng minh họa Jakarta Validation; không phải module nghiệp vụ.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Request hợp lệ"),
            @ApiResponse(responseCode = "400", description = "Request không hợp lệ", content = @Content(schema = @Schema(implementation = com.ecommerce.common.api.ApiResponse.class)))
    })
    @PostMapping("/validation-sample")
    @ResponseStatus(HttpStatus.CREATED)
    public com.ecommerce.common.api.ApiResponse<SampleRequest> validate(@Valid @RequestBody SampleRequest request) {
        return com.ecommerce.common.api.ApiResponse.success("Validation succeeded", request);
    }
}
