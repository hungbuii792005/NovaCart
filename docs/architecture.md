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
