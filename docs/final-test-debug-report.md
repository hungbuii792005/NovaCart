# Báo cáo kiểm thử và debug cuối kỳ — NovaCart

> Chỉ ghi nhận kết quả có trong artifact kiểm thử, Surefire report, tài liệu QA và các lệnh đã thực thi. Kết quả lịch sử được ghi rõ ngày, không coi là một lần chạy mới.

## 1. Phạm vi và ngày kiểm thử

- **Dự án:** NovaCart — Ecommerce Fullstack Modular Monolith.
- **Ngày lập báo cáo:** 06/12/2026.
- **Frontend build/lint xác nhận trong lượt lập báo cáo:** 06/12/2026.
- **Backend Surefire report gần nhất:** 03/12/2026.
- **Đợt debug/E2E/integration đầy đủ:** 20/11/2026, theo [full-debug-report.md](./full-debug-report.md).
- **Đợt Final QA trước đó:** 13/11/2026, theo [final-qa-report.md](./final-qa-report.md).

## 2. Môi trường kiểm thử

| Thành phần | Phiên bản/cấu hình | Bằng chứng |
|---|---|---|
| Hệ điều hành | Windows PowerShell | Báo cáo debug 20/11/2026 |
| Java | 17.0.11 | Báo cáo Final QA/debug |
| Spring Boot | 3.5.7 | backend/pom.xml |
| Maven | Maven Wrapper, Maven 3.10.0 | Báo cáo Phase 1/Final QA |
| Node.js/npm | Node 24.14.1, npm 11.11.0 | Báo cáo debug |
| Frontend | React, TypeScript, Vite 8.3.8, Tailwind CSS | frontend/package.json |
| Browser E2E | Chromium qua Playwright | frontend/playwright.config.ts |
| Database | PostgreSQL 16, Flyway schema version 7 | Báo cáo integration |
| Cache | Redis 7.4-alpine, single-node development | infra/docker-compose.yml |
| Mail | Mailpit v1.27, SMTP 1025/UI 8025 | infra/docker-compose.yml |
| Messaging | Kafka KRaft apache/kafka:3.9.1, một broker | infra/docker-compose.yml |

## 3. Kết quả tổng hợp

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Backend regression | **PASS** — 64 test, 0 failure, 0 error, 0 skipped | backend/target/surefire-reports, cập nhật 03/12/2026 |
| Frontend build | **PASS** — npm run build, Vite build thành công | Chạy 06/12/2026, exit code 0 |
| Frontend lint | **PASS có cảnh báo** — exit code 0 | Chạy 06/12/2026; 1 cảnh báo Fast Refresh |
| Playwright E2E | **PASS** — 13/13 Chromium | Artifact/báo cáo debug ngày 20/11/2026 |
| PostgreSQL/Flyway | **PASS** trong đợt integration | PostgreSQL thật, Flyway version 7 |
| Redis | **PASS** trong đợt integration | Cache hit, TTL, invalidation và fallback |
| Kafka | **PASS** trong đợt integration | Broker/topic/producer/consumer thật |
| Mailpit SMTP | **PASS** trong đợt integration | Mailpit nhận email HTML xác nhận đơn |

Trong lượt lập báo cáo, HTTP health của backend http://localhost:8080/api/v1/health, frontend http://localhost:5173 và Mailpit http://localhost:8025 đều trả lời. Docker CLI trong sandbox bị từ chối quyền truy cập Docker Engine (permission denied), nên trạng thái container không được tuyên bố là kết quả chạy mới. Kết quả PostgreSQL, Redis, Kafka và Mailpit dựa trên đợt integration có artifact ngày 20/11/2026.

## 4. Kết quả theo chức năng

### Authentication và phân quyền — PASS trong backend/E2E

- Đăng ký CUSTOMER bằng dữ liệu test riêng; đăng nhập đúng/sai và đăng xuất.
- Protected route yêu cầu JWT; request không token nhận 401.
- CUSTOMER gọi admin nhận 403; đăng ký công khai không thể tự cấp ADMIN.
- JWT secret không nằm trong source hoặc báo cáo.

Giới hạn: JWT lưu trong memory của phiên browser; reload yêu cầu đăng nhập lại. Access token có thời hạn và chưa có refresh token.

### Product và Category — PASS trong backend/E2E

- Danh sách, chi tiết, tìm kiếm không phân biệt hoa thường, lọc category/giá/trạng thái.
- Phân trang và sorting có tie-breaker ổn định.
- Category/Product CRUD chỉ cho ADMIN; CUSTOMER bị chặn.
- Validation giá, tồn kho, SKU/slug và lỗi trùng dữ liệu.
- Product INACTIVE không xuất hiện trong public catalog/detail.

### Cart — PASS trong backend/E2E

- Thêm sản phẩm, tăng/giảm số lượng và xóa item.
- Không truy cập cart của user khác.
- Từ chối số lượng vượt tồn kho.
- Đã kiểm tra đồng thời thêm sản phẩm và khóa dữ liệu cart theo user.

### Checkout và Order — PASS trong PostgreSQL integration/E2E

- Checkout COD thành công; giá lấy từ backend.
- Lưu snapshot giá/tên trong OrderItem.
- Kiểm tra ownership của địa chỉ.
- Atomic stock update và rollback khi thiếu hàng.
- Idempotency key ngăn tạo đơn trùng theo tuần tự.
- Lịch sử/chi tiết đơn được giới hạn theo user.
- Admin xem đơn và chuyển trạng thái theo transition hợp lệ.

Không triển khai thanh toán online thật.

### Admin Dashboard — PASS trong AdminIntegrationTest/Chromium

- Dashboard lấy số liệu từ database, không hardcode.
- Quản lý Product, Category, Order và User.
- Admin Product list xem được ACTIVE/INACTIVE.
- Backend bảo vệ /api/v1/admin/** bằng role ADMIN.
- CUSTOMER bị chặn ở backend, không chỉ ở frontend.

## 5. Kết quả tích hợp hạ tầng

### PostgreSQL và Flyway — PASS

- PostgreSQL 16 thật và Flyway version 7 đã được xác minh.
- Hibernate dùng ddl-auto=validate.
- Checkout tạo đúng order/item, tổng tiền và tồn kho.
- Khi thiếu tồn kho, request thất bại; tồn kho, cart và lịch sử đơn không bị thay đổi sai.

### Redis — PASS có giới hạn

- Redis 7.4-alpine một instance development.
- Product detail cache dùng key product-detail::{id}, TTL mặc định 600 giây.
- Đã kiểm tra cache hit, TTL, invalidation sau cập nhật sản phẩm/checkout.
- Redis lỗi thì API fallback về PostgreSQL; PostgreSQL là nguồn dữ liệu chính.

Giới hạn: chưa có cluster/sentinel; không dùng Redis cho JWT, session, cart hoặc dữ liệu nhạy cảm.

### Kafka — PASS có giới hạn

- Kafka KRaft một broker, topic order.created.
- Checkout thành công phát OrderCreatedEvent sau commit.
- Producer dùng orderId làm message key; consumer ghi log eventId, eventType, orderId.
- Backend vẫn chạy khi Kafka disabled; Kafka lỗi không rollback order.

Giới hạn: chưa có Transactional Outbox, retry worker hoặc exactly-once. Event có thể mất nếu process dừng sau database commit nhưng trước publish.

### Mailpit — PASS có giới hạn

- Checkout thành công phát email HTML sau commit.
- Rollback không phát email.
- SMTP lỗi không làm mất đơn đã commit.

Giới hạn: email best-effort, chưa có outbox/hàng đợi bền vững.

## 6. Lỗi đã phát hiện và đã khắc phục

| Nhóm lỗi | Nguyên nhân chính | Khắc phục |
|---|---|---|
| Checkout đồng thời/idempotency | Hai transaction đọc cùng cart trước khi xóa | Khóa user/cart và giữ idempotency key/unique constraint |
| Rò dữ liệu giữa phiên | Query/cache frontend dùng chung key | Cô lập query theo user/token và xử lý session hết hạn |
| Checkout chậm khi Mailpit/Kafka lỗi | Tác vụ after-commit chặn HTTP | Xử lý nền, timeout giới hạn, không rollback order |
| Mất đăng nhập khi mở chi tiết | Điều hướng tải lại tài liệu | Dùng React Router Link |
| Thêm cart đồng thời | Race condition khi tạo cart/item | Khóa theo user và xử lý unique conflict |
| Admin sửa product gửi nhầm POST | Form không lưu ID edit | Phân biệt create/update và giữ ảnh hiện tại |
| Cache tồn kho cũ | Chưa evict sau checkout | Evict product detail sau commit |
| Lỗi 422/409 không hiện UI | Mutation không xử lý error | Bổ sung error state/hiển thị inline |
| Validation số điện thoại | DTO chỉ kiểm tra rỗng/độ dài | Bổ sung Jakarta Validation |
| Tràn ngang mobile | Layout/menu/form quá rộng | Responsive layout và giới hạn chiều rộng |
| CORS preflight | Security filter xử lý trước CORS | Cấu hình CORS trong Security filter chain |
| Deep-link category | Dropdown chưa đồng bộ URL | Điều khiển category theo query parameter |
| Lọc giá thập phân | Input number dùng step mặc định | Đặt step 0.01 |
| Public xem product INACTIVE | Detail không lọc status | Public detail chỉ cho ACTIVE |
| Redis lỗi ghi stack trace | Invalidation gọi trực tiếp Redis | Cache error handler và warning có kiểm soát |
| Retry request 4xx | Client retry lỗi nghiệp vụ | Tắt retry cho HTTP 4xx |

Chi tiết ID, file sửa và bằng chứng màn hình nằm trong [full-debug-report.md](./full-debug-report.md). Artifact Chromium nằm tại [frontend/test-results/full-debug-evidence](../frontend/test-results/full-debug-evidence).

## 7. Lỗi và hạn chế còn tồn tại

1. **JWT memory-only:** reload browser yêu cầu đăng nhập lại; chưa có refresh token.
2. **Email/Kafka best-effort:** chưa có Transactional Outbox và retry bền vững.
3. **Topology development:** Redis/Kafka single-node, chưa phải HA production.
4. **Thanh toán:** chỉ COD/ MOCK_OFFLINE, chưa có cổng thanh toán thật.
5. **Lint:** lệnh thành công nhưng còn cảnh báo react(only-export-components) trong frontend/src/auth/AuthContext.tsx.
6. **Browser coverage:** đã kiểm tra Chromium desktop/mobile; chưa có bằng chứng Safari, Firefox hoặc thiết bị vật lý.
7. **External integration test:** phụ thuộc Docker và các cờ RUN_SMTP_INTEGRATION, RUN_REDIS_INTEGRATION, RUN_KAFKA_INTEGRATION.
8. **Dữ liệu demo:** nên dùng database QA/demo riêng khi chạy E2E; không dùng credential thật và không xóa dữ liệu hiện có.

## 8. Artifact và lệnh tham chiếu

- Backend reports: backend/target/surefire-reports/.
- Frontend E2E config/specs: frontend/playwright.config.ts, frontend/e2e/.
- E2E evidence: frontend/test-results/full-debug-evidence/.
- Docker configuration: infra/docker-compose.yml.
- QA report: [final-qa-report.md](./final-qa-report.md).
- Debug report: [full-debug-report.md](./full-debug-report.md).
- Demo guide: [demo-guide.md](./demo-guide.md).

Các lệnh có bằng chứng trong workspace:

~~~powershell
cd backend
.\\mvnw.cmd clean test

cd ..\\frontend
npm run build
npm run lint
npm run test:e2e
~~~

Trong lượt lập báo cáo ngày 06/12/2026:

~~~text
npm run build -> PASS, Vite build thành công, exit code 0
npm run lint  -> PASS, exit code 0, còn 1 cảnh báo Fast Refresh
~~~

## 9. Kết luận

NovaCart đạt mức **sẵn sàng demo và bảo vệ trong phạm vi đồ án**: các luồng Authentication, Product, Cart, Checkout, Order và Admin đã có kiểm thử backend/frontend/browser với service thật; frontend build hiện tại cũng thành công.

**Trạng thái tổng thể: HOÀN TẤT CÓ GIỚI HẠN.**

Chưa kết luận production-ready do còn JWT memory-only, email/Kafka chưa có Outbox/retry bền vững, hạ tầng single-node development, chưa có thanh toán online và chưa kiểm tra đa trình duyệt/thiết bị vật lý.
