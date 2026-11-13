package com.ecommerce.common.health;

import com.ecommerce.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {
    @GetMapping
    @Operation(summary = "Health check", description = "Kiểm tra backend đang hoạt động.")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Backend đang hoạt động"))
    public ApiResponse<String> health() {
        return ApiResponse.success("Service is healthy", "UP");
    }
}
