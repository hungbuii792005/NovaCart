# Kiến trúc Phase 2

Repository là modular monolith gồm backend Spring Boot và frontend React.

- `backend/`: Java 17, Spring Boot 3.5.7, Maven Wrapper, REST API, JPA/Flyway và OpenAPI.
- `frontend/`: React, TypeScript, Vite, Tailwind CSS, Axios, React Router và TanStack Query.
- `infra/`: PostgreSQL 16 chạy bằng Docker Compose.
- `docs/`: tài liệu và tiến độ.

## Nền tảng API

- `ApiResponse<T>` chuẩn hóa thành `success`, `code`, `message`, `data`, `timestamp`.
- `GlobalExceptionHandler` tập trung mapping lỗi validation, malformed request, not found, conflict, business và unexpected exception.
- Error response không chứa stack trace hoặc chi tiết exception nội bộ.
- DTO validation dùng Jakarta Bean Validation; `@ValidEnum` dùng cho chuỗi cần đối chiếu với enum.
- MessageSource dùng bundle `messages_vi.properties`, `messages_en.properties` và fallback `messages.properties`. Locale mặc định là `vi`, có thể chọn English qua `Accept-Language`.
- CORS chỉ cho phép origin cấu hình bởi `CORS_ALLOWED_ORIGINS`, mặc định `http://localhost:5173`.

Frontend gọi `/api/v1` qua Vite proxy trong development. Backend cho phép CORS từ frontend development origin.

Phase 2 chưa tạo module nghiệp vụ User, Product, Category, Cart hoặc Order.
