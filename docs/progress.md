# Progress log

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway V1, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | 14 backend tests, frontend build, validation vi/en, enum, 404, CORS và OpenAPI runtime | — |
| 03 Database ERD | Hoàn tất | Flyway V2 trên PostgreSQL, JPA validate, 17 backend tests, repository/constraint integration tests | — |
| 04 User Auth | Hoàn tất | Flyway V3 PostgreSQL, authentication integration tests, JWT/401/403/role tests, 24 tests | — |
| 05 Catalog CRUD | Hoàn tất | Flyway V4/V5 PostgreSQL, 32 backend tests, service/controller/repository/constraint/pagination/security tests, frontend build | — |
| 06 Search/Filter | Hoàn tất | Flyway V6 PostgreSQL, Specification integration tests, 38 backend tests, frontend build, SQL-like input/security visibility checks | — |
| 07 Cart/Checkout | Hoàn tất | Flyway V7 PostgreSQL, cart/checkout/order integration tests, rollback/idempotency/ownership/concurrent atomic stock, 43 backend tests, frontend build | Chưa triển khai Phase 8 |

## Xác minh Phase 7 — 13/11/2026

- Đã kiểm tra Cart, CartItem, Order, OrderItem, User, Product và schema trước khi code; không tạo trùng Entity/Repository/migration cũ.
- Migration mới [V7__add_addresses_and_checkout_idempotency.sql](../backend/src/main/resources/db/migration/V7__add_addresses_and_checkout_idempotency.sql) tạo `addresses`, `orders.checkout_key` và unique `(user_id, checkout_key)`.
- Cart API dùng user hiện tại từ JWT, không nhận userId và không cho truy cập item/cart của user khác.
- Checkout kiểm tra address ownership, tính tiền từ Product database, lưu snapshot OrderItem, dùng COD/`MOCK_OFFLINE`.
- Stock decrement dùng atomic PostgreSQL update trong transaction; thiếu hàng rollback order/stock/cart.
- Checkout lặp cùng idempotency key trả lại order hiện có; unique constraint bảo vệ duplicate.
- Order list/detail lọc theo user hiện tại, chống IDOR.
- Cart/Checkout/Orders không có JWT trả 401; Address CRUD chưa thuộc phase, checkout dùng address row thuộc user.
- PostgreSQL thật đã validate và áp dụng Flyway đến schema version 7; `ddl-auto=validate` pass.
- Kết quả cuối: `Tests run: 43, Failures: 0, Errors: 0`, `BUILD SUCCESS`; `npm run build` PASS.
- Không triển khai Redis, Kafka, frontend UI hoặc Phase 8.

Phase 7 hoàn thành. Không triển khai Phase 8 khi chưa có xác nhận của người dùng.
