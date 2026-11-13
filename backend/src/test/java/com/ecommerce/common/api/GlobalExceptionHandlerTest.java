package com.ecommerce.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;

@SpringBootTest
class GlobalExceptionHandlerTest {
    @Autowired
    private GlobalExceptionHandler handler;

    @Test
    void mapsResourceNotFoundTo404() {
        var response = handler.handleNotFound(new ResourceNotFoundException("resource.notFound"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void mapsConflictTo409() {
        var response = handler.handleConflict(new ConflictException("conflict"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo("CONFLICT");
    }

    @Test
    void mapsBusinessExceptionTo422() {
        var response = handler.handleBusiness(new BusinessException("business.error"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody().code()).isEqualTo("BUSINESS_ERROR");
    }

    @Test
    void doesNotExposeUnexpectedExceptionDetails() {
        var response = handler.handleUnexpected(new IllegalStateException("database-password-secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().message()).doesNotContain("database-password-secret");
    }
}
