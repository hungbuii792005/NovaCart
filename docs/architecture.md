# Kiến trúc Phase 7

Repository là modular monolith gồm backend Spring Boot, frontend React và PostgreSQL.

- `backend/`: Java 17, Spring Boot 3.5.7, Maven Wrapper, REST API, JPA/Flyway và OpenAPI.
- `frontend/`: React, TypeScript, Vite, Tailwind CSS, Axios, React Router và TanStack Query.
- `infra/`: PostgreSQL 16 chạy bằng Docker Compose.

## Persistence và catalog

Category/Product REST boundary chỉ dùng DTO. Public GET dùng pagination/sort whitelist; Product search dùng JPA Specification/Criteria, không ghép SQL string. Product list batch-load images để tránh N+1. Product có BigDecimal price, SKU unique và stock.

## Cart và checkout

- Cart lookup dùng JWT subject/email, không nhận userId từ client.
- Checkout kiểm tra address qua `findByIdAndUserId`, snapshot shipping fields và giá/line total vào order.
- Stock dùng PostgreSQL atomic update `WHERE stock >= quantity`; không decrement nếu thiếu hàng.
- `@Transactional` bao quanh stock update, order/order-items creation và cart clearing; exception rollback toàn bộ.
- `orders.checkout_key` unique theo user hỗ trợ idempotency và duplicate protection.
- Order queries luôn lọc theo user hiện tại để chống IDOR.
- Không triển khai online payment, email/Kafka/Redis hoặc frontend UI ở Phase 7.
## Phase 8 — Customer frontend

React Router tổ chức các route public cho catalog và route protected cho profile, address, cart, checkout, orders. `AuthProvider` cấp token trong memory cho Axios interceptor; response 401 phát event xoá phiên để người dùng đăng nhập lại. Các trang dùng React Query để cache/invalidate dữ liệu backend thật và hiển thị loading, empty, error state. Address service dùng repository query theo `userId`, không cho IDOR.
