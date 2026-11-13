package com.ecommerce.user.controller;

import com.ecommerce.auth.dto.UserProfileResponse;
import com.ecommerce.auth.security.UserPrincipal;
import com.ecommerce.auth.service.AuthenticationService;
import com.ecommerce.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final AuthenticationService authenticationService;

    public UserController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @GetMapping("/me")
    @Operation(summary = "Current user profile", description = "Trả profile của user từ JWT subject; không trả password hash.")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success("Current user retrieved", authenticationService.currentUser(principal.getUsername()));
    }
}
