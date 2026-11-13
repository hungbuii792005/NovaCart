# Kiến trúc Phase 3

Repository là modular monolith gồm backend Spring Boot, frontend React và PostgreSQL.

- `backend/`: Java 17, Spring Boot 3.5.7, Maven Wrapper, REST API, JPA/Flyway và OpenAPI.
- `frontend/`: React, TypeScript, Vite, Tailwind CSS, Axios, React Router và TanStack Query.
- `infra/`: PostgreSQL 16 chạy bằng Docker Compose.

## Persistence core

Phase 3 bổ sung các aggregate/table core: users, categories, products, product_images, carts, cart_items, orders và order_items. Entity chỉ thuộc persistence layer; REST API sẽ dùng DTO ở các phase nghiệp vụ.

- Tiền dùng `BigDecimal`/`NUMERIC(19,2)`.
- Product có `@Version` để chuẩn bị optimistic locking.
- Quan hệ đọc dùng `LAZY`; không dùng cascade delete giữa user/category/product.
- Order item lưu snapshot sản phẩm và giá; product có thể bị xóa mà không mất lịch sử order.
- Hibernate dùng `ddl-auto=validate`; mọi thay đổi schema đi qua Flyway.
- `roles` dành cho Phase 4; `addresses` chưa tạo vì order lưu shipping snapshot.

Chi tiết ERD và Data Dictionary nằm trong [database-erd.md](./database-erd.md).

## Authentication

- `auth/controller` nhận DTO và trả `ApiResponse`, không trả Entity.
- `AuthenticationService` đăng ký với BCrypt, cấp CUSTOMER mặc định, login qua `AuthenticationManager` và cấp JWT.
- `JwtAuthenticationFilter` xác thực Bearer token cho mỗi request; session policy là STATELESS.
- JWT access token có hạn 900 giây; secret lấy từ `JWT_SECRET` và không có default secret trong source.
- `GET /api/v1/users/me` dùng subject email từ token để chống IDOR.
- `/api/v1/admin/**` yêu cầu `ROLE_ADMIN`; không có admin account mặc định.
- Refresh token để phase sau vì đề cương chưa bắt buộc.

## Catalog API

- Category/Product controller chỉ nhận/trả DTO; entity không đi qua REST boundary.
- Public GET dùng page/size/sort whitelist; không triển khai keyword/filter nâng cao của Phase 6.
- Admin write được bảo vệ bằng `@PreAuthorize("hasRole('ADMIN')")`; anonymous/CUSTOMER không có quyền.
- Product list batch-load ProductImage theo product IDs để tránh N+1.
- Product delete kiểm tra cart reference; Category delete kiểm tra product reference.
- Product images không dùng JPA cascade nguy hiểm; update xóa ảnh cũ rồi flush trước khi insert ảnh mới trong cùng transaction.

## Search và filtering

- `ProductSpecification` tạo predicates động cho keyword, category ID/slug, price range và public status.
- Product public endpoint luôn thêm predicate `status = ACTIVE`; status hidden không thể lộ qua query.
- `JpaSpecificationExecutor` giữ query type-safe; không ghép chuỗi SQL từ input.
- V6 tạo PostgreSQL `pg_trgm` indexes trên `lower(name)`/`lower(sku)` và composite index cho category/status/price.
- Product pagination dùng sort whitelist và `id ASC` tie-breaker.
