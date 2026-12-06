# Kiến trúc Phase 7

Repository là modular monolith gồm backend Spring Boot, frontend React và PostgreSQL.

- `backend/`: Java 17, Spring Boot 3.5.7, Maven Wrapper, REST API, JPA/Flyway và OpenAPI.
- `frontend/`: React, TypeScript, Vite, Tailwind CSS, Axios, React Router và TanStack Query.
- `infra/`: PostgreSQL 16 chạy bằng Docker Compose.

## Persistence và catalog

Category/Product REST boundary chỉ dùng DTO. Public GET dùng pagination/sort whitelist; Product search dùng JPA Specification/Criteria, không ghép SQL string. Product list batch-load images để tránh N+1. Product có BigDecimal price, SKU unique và stock.

Ảnh sản phẩm được lưu dưới dạng đường dẫn và mô tả trong PostgreSQL. Frontend phục vụ tài nguyên demo từ `public/products/`. Admin chỉnh danh sách ảnh qua Product REST API, theo thứ tự hiển thị trong form.

## Cart và checkout

- Cart lookup dùng JWT subject/email, không nhận userId từ client.
- Checkout kiểm tra address qua `findByIdAndUserId`, snapshot shipping fields và giá/line total vào order.
- Stock dùng PostgreSQL atomic update `WHERE stock >= quantity`; không decrement nếu thiếu hàng.
- `@Transactional` bao quanh stock update, order/order-items creation và cart clearing; exception rollback toàn bộ.
- `orders.checkout_key` unique theo user hỗ trợ idempotency và duplicate protection.
- Checkout và thao tác giỏ giữ cùng khóa dòng khách hàng trong PostgreSQL. Checkout kiểm tra idempotency key dưới khóa, rồi cập nhật tồn kho theo thứ tự ID sản phẩm.
- Product detail đọc từ Redis khi có cache. Checkout evict các mục tồn kho thay đổi sau commit, còn tính giá và trừ tồn kho sử dụng PostgreSQL.
- Email và Kafka chạy bất đồng bộ sau commit qua executor giới hạn. Giới hạn chờ SMTP và Kafka cấu hình theo môi trường.
- Order queries luôn lọc theo user hiện tại để chống IDOR.
- Không triển khai online payment, email/Kafka/Redis hoặc frontend UI ở Phase 7.
## Phase 8 — Customer frontend

React Router tổ chức các route public cho catalog và route protected cho profile, address, cart, checkout, orders. `AuthProvider` cấp token trong memory cho Axios interceptor; response 401 phát event xoá phiên để người dùng đăng nhập lại. Các trang dùng React Query để cache/invalidate dữ liệu backend thật và hiển thị loading, empty, error state. Address service dùng repository query theo `userId`, không cho IDOR.

Khi phiên hết hạn, đổi tài khoản hoặc đăng xuất, frontend xóa cache truy vấn riêng tư. Cart, address và orders dùng query key theo ID khách hàng.
