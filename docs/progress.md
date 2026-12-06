# Progress log

## Rà soát danh mục và ảnh catalog — 03/12/2026

- Đã nạp 10 sản phẩm demo vào PostgreSQL local qua [`infra/demo-catalog.sql`](../infra/demo-catalog.sql). Catalog có 16 sản phẩm đang hiển thị, gồm 6 Electronics, 5 Books và 5 Lifestyle. Đã đổi ảnh chính của NovaKeys Mechanical Keyboard, NovaSound Wireless Headphones và NovaLight Desk Lamp.
- Bộ lọc khách chỉ hiện danh mục `ACTIVE`. Admin chỉnh trạng thái danh mục, thêm, thay hoặc bỏ ảnh bằng URL HTTP(S) hay đường dẫn nội bộ `/products/`. Ảnh hiện tại được giữ khi chỉ sửa thông tin sản phẩm.
- Tạo 7 ảnh WebP bằng ImageGen tích hợp tại [`frontend/public/products/catalog/`](../frontend/public/products/catalog/). Prompt dùng cảnh chụp studio chân thực, một sản phẩm căn giữa, góc ba phần tư, nền xám lạnh nhạt, bóng mềm, ánh sáng tán xạ và không có logo hoặc chữ. Các chủ thể là bàn phím cơ, tai nghe chụp tai, đèn bàn LED, chuột không dây, hub USB-C, tấm lót bàn nỉ và cốc gốm xanh.
- Maven regression catalog 12/12, Playwright Chromium 14/14, frontend build và lint exit 0. Lint còn một cảnh báo Fast Refresh. Đã kiểm tra catalog đang phục vụ tại cổng 5173, lọc ba danh mục, phân trang 12/4, tải ảnh thật và trang chi tiết mobile 375 px. Bộ kiểm thử Admin dùng backend QA riêng có bản code mới.

## Debug sau Phase 13 — 20/11/2026

- Đã sửa 16 lỗi tái hiện được qua Chromium và API thật, gồm 2 P0, 5 P1, 7 P2 và 2 P3.
- Maven 64/64 với tích hợp thật, Playwright Chromium 13/13, frontend build và lint exit 0. Lint còn một warning Fast Refresh.
- Checkout COD và Admin Dashboard đã chạy trực tiếp trên PostgreSQL QA. Redis, Mailpit và Kafka đã được kiểm tra cả khi hoạt động và khi backend trỏ đến cổng đóng.
- Kết luận READY FOR DEMO cho luồng đã xác minh. Bước tái hiện, giới hạn và ảnh lưu tại [báo cáo debug](./full-debug-report.md).

## Phase 13 — Final QA

- Docker Compose config PASS; PostgreSQL, Redis, Kafka KRaft và Mailpit healthy.
- Health/Swagger/OpenAPI/Flyway version 7 PASS; security/Git hygiene không phát hiện Critical/High.
- Backend regression: 63 test, 0 failure/error, 5 conditional skipped, `BUILD SUCCESS`.
- Frontend build PASS, lint exit 0 với warning; Playwright E2E 9/9 PASS.
- Đã tạo [final-qa-report.md](./final-qa-report.md) và [demo-guide.md](./demo-guide.md).
- Phase 13: Hoàn tất có giới hạn; không triển khai phase mới.

## Phase 12 — Kafka Basic Integration

- Thêm Kafka KRaft `apache/kafka:3.9.1`, topic `order.created`, Spring Kafka producer/consumer và cấu hình `KAFKA_ENABLED`.
- Checkout publish domain event sau `AFTER_COMMIT`; Kafka event chỉ gồm eventId/eventType/version/orderId/occurredAt, không chứa PII.
- Consumer validate event và ghi log, không thay đổi Order/email/inventory. Invalid message bị discard sau 0 retry có kiểm soát.
- Kafka thật: broker healthy, topic tồn tại, Producer gửi và Consumer nhận event key `orderId`; transaction after-commit/rollback integration PASS.
- Regression với Kafka disabled: Maven Surefire 63 test, 0 failure/error, 5 intentional skipped integration tests, `BUILD SUCCESS`.
- Phase 12 hoàn tất có giới hạn vì chưa có Transactional Outbox, retry bền vững hoặc exactly-once; không triển khai Phase 13.

## Phase 11 — Redis Cache

- Thêm Redis `7.4-alpine` vào Docker Compose, bind localhost port 6379 và healthcheck; Mailpit/PostgreSQL vẫn hoạt động.
- Cache product detail DTO với key `product-detail::{id}`, TTL 600 giây, JSON serializer typed; không cache entity/JWT/cart/PII.
- Invalidation sau commit cho Product create/update/delete; Category thay đổi clear product-detail cache.
- Redis thật: `RedisCacheIntegrationTest` PASS, chứng minh cache hit, TTL và evict; fallback thực tế khi Redis stopped: product API vẫn HTTP 200 từ PostgreSQL.
- Full Maven clean test: 55 test, 0 failure, 0 error, 2 integration test skipped khi không bật env (`RUN_REDIS_INTEGRATION`, `RUN_SMTP_INTEGRATION`), `BUILD SUCCESS`.
- Phase 11 hoàn tất có giới hạn vì chưa có distributed cache topology và cache search/filter; không triển khai Phase 12.

## Phase 10 — Email Integration

- Thêm Spring Mail, Thymeleaf, EmailService và template `email/order-confirmation.html`.
- Checkout phát `OrderConfirmationEvent`; listener chỉ gửi sau `AFTER_COMMIT`. SMTP failure không throw ngược về checkout.
- Mailpit Docker thật đã nhận email sau checkout thành công: message count tăng từ 1 lên 2.
- `EmailServiceTest`: 3/3 PASS; `OrderEmailTransactionTest`: 2/2 PASS; `EmailSmtpIntegrationTest`: 1/1 PASS khi `RUN_SMTP_INTEGRATION=true`.
- Full Maven clean test: 54 test, 0 failure, 0 error, 1 SMTP test skipped khi không bật env, `BUILD SUCCESS`.
- Phase 10 hoàn tất có giới hạn vì chưa có Outbox/retry bền vững; không triển khai Phase 11/12.

## Phase 9 — Admin Dashboard

- Admin API gồm dashboard, product list, order list/detail/status transition và user list; tất cả yêu cầu role ADMIN.
- Dashboard dùng `BigDecimal`/SUM để tính doanh thu và loại trừ `CANCELLED`; không trả password hash/JWT secret.
- `AdminIntegrationTest` 2/2 PASS; Maven Surefire 48 test, 0 failure, 0 error, `BUILD SUCCESS`.
- Playwright Chromium E2E 9/9 PASS trên backend/PostgreSQL thật: dashboard, products, categories, orders, users và CUSTOMER guard.
- Dev provisioning không có default account, chỉ bật bằng profile `dev` + environment variables; production mặc định disabled.
- Phase 9 hoàn tất có giới hạn do JWT vẫn memory-only và chưa triển khai Phase 10.

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway V1, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | 14 backend tests, frontend build, validation vi/en, enum, 404, CORS và OpenAPI runtime | — |
| 03 Database ERD | Hoàn tất | Flyway V2 trên PostgreSQL, JPA validate, 17 backend tests, repository/constraint integration tests | — |
| 04 User Auth | Hoàn tất | Flyway V3 PostgreSQL, authentication integration tests, JWT/401/403/role tests, 24 tests | — |
| 05 Catalog CRUD | Hoàn tất | Flyway V4/V5 PostgreSQL, 32 backend tests, service/controller/repository/constraint/pagination/security tests, frontend build | — |
| 06 Search/Filter | Hoàn tất | Flyway V6 PostgreSQL, Specification integration tests, 38 backend tests, frontend build, SQL-like input/security visibility checks | — |
| 07 Cart/Checkout | Hoàn tất | Flyway V7 PostgreSQL, cart/checkout/order integration tests, rollback/idempotency/ownership/concurrent atomic stock, 43 backend tests, frontend build | — |
| 08 Frontend Customer | Hoàn tất có giới hạn | Address API ownership tests, 46 backend tests, Playwright 7/7 Chromium E2E, frontend build/lint; frontend dùng API thật | Token chỉ giữ trong memory; report runtime không commit |

## Xác minh E2E Phase 8 — 13/11/2026

- Browser Chromium tích hợp, frontend `http://localhost:5173`, backend `http://localhost:8080`, PostgreSQL 16 Docker thật, Flyway schema version 7.
- PASS: đăng ký CUSTOMER UUID riêng, đăng nhập, đăng xuất, protected route, product list/detail, search `SearchAlpha`, filter/sort và pagination.
- PASS: thêm sản phẩm vào cart, tăng số lượng 1 → 2, tổng tiền backend 200 → 400, thêm/chọn address, checkout COD, order detail và order history.
- PASS: browser fetch thật trả 401 khi không token, 403 khi CUSTOMER gọi admin path, 400 validation và 422 khi thêm product stock 0.
- PASS: mobile 375×812 và desktop 1440×900 không có horizontal overflow. Sau khi sửa DTO mapping pagination/order, public flow không có console error, request failure hoặc page error.
- Đã sửa hai lỗi frontend phát hiện trong E2E: pagination dùng nhầm `first/last` thay vì mapping `page/totalPages`; orders đọc nhầm Page trong khi backend trả mảng `OrderResponse[]`.
- CORS: cả `localhost:5173` và `127.0.0.1:5173` PASS sau khi bổ sung cả hai origin vào giá trị development mặc định; `CORS_ALLOWED_ORIGINS` vẫn có thể ghi đè bằng biến môi trường.

## Playwright E2E artifacts — Phase 8

- Config: `frontend/playwright.config.ts`; specs: `frontend/e2e/auth.spec.ts`, `frontend/e2e/catalog.spec.ts`, `frontend/e2e/shopping.spec.ts`.
- Lệnh: `cd frontend; npm run test:e2e`.
- Kết quả thực tế: `7 passed (10.1s)`, exit code 0, Chromium, 1 worker, không mock API.
- Cấu hình `screenshot: only-on-failure`, `trace: retain-on-failure`, `video: retain-on-failure`; artifact được tạo khi lần chạy lỗi và bị ignore bởi Git.
- Đã sửa lỗi trong quá trình E2E: mapping pagination/order response, Address query cache sau create/update, và selector test không phù hợp với native form validation.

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
