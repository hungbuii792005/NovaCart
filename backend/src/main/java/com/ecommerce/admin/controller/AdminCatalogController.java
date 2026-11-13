package com.ecommerce.admin.controller;

import com.ecommerce.common.api.ApiResponse;
import com.ecommerce.common.dto.PageResponse;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.service.ProductService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogController {
    private final ProductService productService;
    public AdminCatalogController(ProductService productService) { this.productService = productService; }

    @GetMapping
    public ApiResponse<PageResponse<ProductResponse>> products(@RequestParam(required = false) String keyword,
                                                               @RequestParam(required = false) ProductStatus status,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size,
                                                               @RequestParam(defaultValue = "createdAt,DESC") String sort) {
        return ApiResponse.success("Admin products retrieved", productService.findAllAdmin(keyword, status, page, size, sort));
    }
}
