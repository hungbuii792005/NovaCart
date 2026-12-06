# Ecommerce Fullstack

Trang Admin Products hỗ trợ thêm, thay và bỏ ảnh bằng URL hoặc đường dẫn `/products/`. Catalog demo có 10 sản phẩm bổ sung trong ba danh mục và ảnh cục bộ. Xem [cách nạp dữ liệu demo](./docs/demo-guide.md#nạp-catalog-demo).

## Debug sau Phase 13

Kết quả tái hiện, bản sửa và bằng chứng Chromium/PostgreSQL của đợt kiểm thử ngày 20/11/2026 có trong [báo cáo debug](./docs/full-debug-report.md). Khi chạy suite E2E, dùng database QA và ADMIN provisioned trong profile `dev`. Hướng dẫn khởi chạy nằm trong [demo guide](./docs/demo-guide.md).

## Phase 13 — Final QA

Final QA đã kiểm tra backend regression, frontend build/lint, Playwright E2E, PostgreSQL/Flyway, Redis, Kafka, Mailpit, Swagger, security cơ bản và Docker Compose. Xem [docs/final-qa-report.md](./docs/final-qa-report.md) và [docs/demo-guide.md](./docs/demo-guide.md).

Kết luận: **Hoàn tất có giới hạn**. Các luồng chính PASS với service thật; giới hạn còn lại là không có Transactional Outbox/retry bền vững, JWT memory-only và các topology distributed chỉ là single-node development.

## Phase 12 — Kafka Basic Integration

Kafka được tích hợp đơn giản để phát sự kiện `order.created` sau khi checkout commit thành công.

- Kafka KRaft một broker: `apache/kafka:3.9.1`, host port `9092`, không dùng ZooKeeper.
- Topic: `order.created`, 1 partition, 1 replica.
- Producer dùng `KafkaTemplate`, message key là `orderId`.
- Consumer dùng `@KafkaListener`, chỉ validate và ghi log `eventId`, `eventType`, `orderId`; không thay đổi Order và không gửi email.
- Kafka mặc định disabled qua `KAFKA_ENABLED=false`; backend và Checkout vẫn chạy khi Kafka tắt/không khả dụng.
- Event schema: `eventId`, `eventType`, `version`, `orderId`, `occurredAt`; không chứa JWT, password hoặc PII.

Chạy Kafka:

```powershell
docker compose -f infra/docker-compose.yml up -d kafka
docker exec ecommerce-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

Bật Kafka cho backend:

```powershell
$env:KAFKA_ENABLED = "true"
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
cd backend
.\\mvnw.cmd spring-boot:run
```

Sau checkout thành công, kiểm tra log producer/consumer có cùng `orderId` và `eventId`. Producer chạy sau `AFTER_COMMIT`, không chờ Kafka trong transaction Checkout. Không có Transactional Outbox nên event có thể mất nếu process dừng sau database commit nhưng trước lúc publish; không tuyên bố exactly-once.

## Phase 11 — Redis Cache cơ bản

- Redis `7.4-alpine` chạy một instance development tại `127.0.0.1:6379`, có healthcheck; PostgreSQL volume và Mailpit không thay đổi.
- Spring Cache/Redis được bật với TTL product detail mặc định 600 giây (`PRODUCT_DETAIL_CACHE_TTL_SECONDS`).
- Cache duy nhất dữ liệu công khai `GET /api/v1/products/{id}` với key `product-detail::{id}` và JSON serializer typed cho `ProductResponse`.
- Product/Category create, update, delete phát invalidation event sau commit; Product detail bị evict theo ID, Category thay đổi sẽ clear product-detail cache.
- Checkout evict product detail theo sản phẩm có tồn kho thay đổi sau commit.
- Redis lỗi đọc/ghi/evict được xử lý bởi `CacheErrorHandler`; API fallback PostgreSQL. Checkout, tồn kho, JWT, email và dữ liệu riêng tư không dùng Redis.

Chạy Redis:

```powershell
docker compose -f infra/docker-compose.yml up -d redis
```

Kiểm tra cache: gọi product detail lần đầu, xem key `product-detail::{id}` bằng `redis-cli -h 127.0.0.1 -p 6379 TTL "product-detail::{id}"`, sau đó gọi lại; admin cập nhật product sẽ evict key sau commit.

Phase 11 không triển khai Redis Cluster, Sentinel, Streams, session/cart cache hoặc cache search/filter toàn bộ tổ hợp. Redis chỉ là cache phụ; PostgreSQL vẫn là nguồn dữ liệu chính.

## Phase 10 — Email Integration cơ bản

- Spring Mail + Thymeleaf gửi email xác nhận đơn hàng bằng HTML template tiếng Việt.
- Checkout publish event trong transaction; `OrderEmailListener` dùng `@TransactionalEventListener(AFTER_COMMIT)`, vì vậy rollback không gửi email.
- Lỗi SMTP chỉ ghi warning và không làm mất đơn hàng đã commit.
- Mailpit chạy bằng Docker Compose: SMTP `localhost:1025`, UI `http://localhost:8025`.
- Cấu hình qua environment: `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS`, `EMAIL_ENABLED`, `EMAIL_FROM`.

Chạy Mailpit: `docker compose -f infra/docker-compose.yml up -d mailpit`.

Bật email local bằng `EMAIL_ENABLED=true`, `MAIL_HOST=localhost`, `MAIL_PORT=1025`, `EMAIL_FROM=no-reply@ecommerce.local` trước khi chạy backend.

SMTP integration test: đặt `RUN_SMTP_INTEGRATION=true` rồi chạy `.\mvnw.cmd -Dtest=EmailSmtpIntegrationTest test`.

Phase 10 không có hàng đợi bền vững, retry worker hoặc outbox; nếu ứng dụng gặp sự cố sau commit nhưng trước khi SMTP gửi thành công, email có thể bị mất.

## Phase 9 — Admin Dashboard

Phase 9 bổ sung Admin Dashboard kết nối backend/PostgreSQL thật.

- API mới: `GET /api/v1/admin/dashboard`, `GET /api/v1/admin/products`, `GET /api/v1/admin/orders`, `GET /api/v1/admin/orders/{id}`, `PATCH /api/v1/admin/orders/{id}/status`, `GET /api/v1/admin/users`.
- Product/Category write API Phase 5 được tái sử dụng; Admin product list xem được cả `ACTIVE` và `INACTIVE`.
- Dashboard lấy counts, doanh thu loại trừ `CANCELLED`, thống kê trạng thái và đơn gần đây từ database, không hardcode.
- Order transition: `PENDING → CONFIRMED/CANCELLED`, `CONFIRMED → SHIPPED/CANCELLED`, `SHIPPED → COMPLETED`; trạng thái cuối không chuyển tiếp.
- Frontend routes: `/admin`, `/admin/products`, `/admin/categories`, `/admin/orders`, `/admin/orders/:id`, `/admin/users`.
- Backend dùng `@PreAuthorize("hasRole('ADMIN')")`; CUSTOMER không thể vượt qua bằng frontend route.
- ADMIN provisioning chỉ dev-only: mặc định tắt, chỉ profile `dev` khi bật `APP_ADMIN_PROVISIONING_ENABLED=true` và cung cấp email/password qua environment. Không có default ADMIN production.

Xác minh Phase 9: `AdminIntegrationTest` 2/2 PASS; Maven Surefire 48 test, 0 failure, 0 error, `BUILD SUCCESS`; frontend build PASS; Playwright Chromium 9/9 PASS với backend/PostgreSQL thật. Lint exit 0 còn cảnh báo style. Chưa triển khai Phase 10.

Bộ khung dự án website thương mại điện tử dùng Java 17, Spring Boot 3, React, TypeScript và PostgreSQL.

## Cấu trúc

- `backend/`: Spring Boot 3.5.7, Maven Wrapper, REST API, JPA, Flyway và OpenAPI.
- `frontend/`: React, TypeScript, Vite, Tailwind CSS, Axios, React Router và TanStack Query.
- `infra/`: PostgreSQL 16 chạy bằng Docker Compose.
- `docs/`: tài liệu kiến trúc, API và tiến độ.
- `prompts/`: lộ trình triển khai từng phase.

## Chạy Phase 1 trên Windows PowerShell

Yêu cầu: JDK 17, Node.js/npm và Docker Desktop. Không cần cài Maven toàn hệ thống vì backend có Maven Wrapper.

```powershell
docker compose -f infra/docker-compose.yml up -d

cd backend
Copy-Item .env.example .env -ErrorAction SilentlyContinue
.\mvnw.cmd spring-boot:run

# Terminal khác
cd frontend
Copy-Item .env.example .env -ErrorAction SilentlyContinue
npm install
npm run dev
```

URL:

- Frontend: `http://localhost:5173`
- API health: `http://localhost:8080/api/v1/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Backend đọc kết nối database từ biến môi trường trong [backend/.env.example](./backend/.env.example). Không commit file `.env` thật.

## Dependency Phase 1

- Spring Boot `3.5.7`
- Java `17.0.11`
- PostgreSQL `16-alpine`
- springdoc-openapi `2.8.13`
- React `19.3.1`, Vite `8.3.8`, TypeScript `7.0.2`, Tailwind CSS `4.3.5`

## Xác minh Phase 1 — 13/11/2026

- `java -version` và `.\mvnw.cmd -version`: Java 17.0.11; Maven Wrapper dùng Maven 3.10.0.
- `docker compose config --quiet`: hợp lệ; PostgreSQL 16 Alpine đang `healthy` trên cổng 5432.
- Flyway kết nối PostgreSQL thật và migration `V1__create_schema_metadata.sql` đã thành công.
- `GET /api/v1/health`: HTTP 200, trả đủ `success`, `message`, `data`, `timestamp`.
- Swagger `/swagger-ui.html`: HTTP 302 → HTTP 200; `/v3/api-docs`: HTTP 200.
- CORS preflight từ `http://localhost:5173` thành công.
- `npm run build`: thành công; browser hiển thị `Backend: UP — Service is healthy` từ API thật qua Vite proxy.
- Workspace hiện chưa có thư mục `.git`, nên chưa thể chạy `git status` hoặc xác nhận tracked files. Root `.gitignore`, [backend/.gitignore](./backend/.gitignore) và [frontend/.gitignore](./frontend/.gitignore) loại trừ `.env`, `node_modules/`, `target/` và `dist/`.

## Phase 2 — Foundation

Phase 2 bổ sung chuẩn API/error và validation nền tảng:

- `ApiResponse<T>` gồm `success`, `code`, `message`, `data`, `timestamp`.
- Global exception handler cho validation, malformed request, 404, conflict, business error và unexpected error.
- MessageSource vi/en; mặc định `vi`, hỗ trợ `Accept-Language: en-US`.
- `@ValidEnum` và DTO mẫu tại `/api/v1/foundation/validation-sample`.
- CORS đọc từ `CORS_ALLOWED_ORIGINS`, mặc định `http://localhost:5173`.
- Maven profiles `dev`, `test`, `prod` tương ứng Spring profiles.

Ví dụ thành công:

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Validation succeeded",
  "data": { "name": "Alice", "email": "alice@example.com", "status": "ACTIVE" },
  "timestamp": "2026-11-13T09:53:21Z"
}
```

Ví dụ lỗi validation:

```json
{
  "success": false,
  "code": "VALIDATION_ERROR",
  "message": "Thông tin request không hợp lệ",
  "data": { "email": "Email không đúng định dạng" },
  "timestamp": "2026-11-13T09:53:22Z"
}
```

## Phase 3 — Database ERD và persistence core

Phase 3 đã tạo migration V2, Entity và Repository cho `users`, `categories`, `products`, `product_images`, `carts`, `cart_items`, `orders` và `order_items`. Xem ERD/Data Dictionary tại [docs/database-erd.md](./docs/database-erd.md).

Phase này chưa tạo `roles`, `addresses`, authentication, REST CRUD, cart service hoặc checkout. `roles` thuộc Phase 4; shipping address được lưu snapshot trong order để bảo toàn lịch sử.

## Phase 4 — Authentication và Authorization

Phase 4 bổ sung Spring Security 6 stateless, BCrypt, JWT access token 15 phút và role `CUSTOMER`/`ADMIN`.

Thiết lập secret trước khi chạy auth:

```powershell
$env:JWT_SECRET = "generate-a-random-secret-with-at-least-32-characters"
cd backend
.\mvnw.cmd spring-boot:run
```

Endpoint:

- `POST /api/v1/auth/register`: public, luôn cấp `CUSTOMER`.
- `POST /api/v1/auth/login`: public, trả JWT access token.
- `GET /api/v1/users/me`: yêu cầu `Authorization: Bearer <token>`.
- `/api/v1/admin/**`: yêu cầu role `ADMIN`.

Phase này chưa triển khai refresh token; access token hết hạn sau 900 giây và client cần đăng nhập lại. JWT secret chỉ đọc từ `JWT_SECRET`, không commit `.env` hoặc secret thật.

## Phase 5 — Category/Product CRUD

Phase 5 bổ sung public read và admin-only write cho Category/Product.

- Category: `GET /api/v1/categories`, `GET /api/v1/categories/{id}`, `POST`, `PUT`, `DELETE`.
- Product: `GET /api/v1/products`, `GET /api/v1/products/{id}`, `POST`, `PUT`, `DELETE`.
- Read public; create/update/delete yêu cầu `ROLE_ADMIN`; CUSTOMER nhận `403`.
- Pagination: `page`, `size`, `sort=field,DIRECTION`; size tối đa 100 và sort field có whitelist.
- Product dùng `BigDecimal`, stock/price không âm, SKU và slug unique.
- Migration V4 thêm `products.sku`; V5 thêm unique category-name index; không sửa V1–V3.
- Category không xóa nếu đang có product; product image update flush/delete an toàn trong transaction.

Ví dụ tạo category:

```json
{
  "name": "Books",
  "slug": "books",
  "description": "Books category",
  "status": "ACTIVE"
}
```

Ví dụ tạo product:

```json
{
  "categoryId": 1,
  "name": "Device",
  "slug": "device-1",
  "sku": "SKU-DEVICE-1",
  "description": "Demo device",
  "price": 125000.00,
  "stock": 10,
  "status": "ACTIVE",
  "images": [{ "imageUrl": "https://example.com/device.jpg", "sortOrder": 0 }]
}
```

## Phase 6 — Product Search/Filter

Mở rộng `GET /api/v1/products` bằng Spring Data JPA Specification:

```text
GET /api/v1/products?keyword=phone&categorySlug=electronics&minPrice=100&maxPrice=1000&status=ACTIVE&page=0&size=20&sort=price,ASC
```

- Keyword không phân biệt hoa thường trên `name` và `sku`.
- Có thể kết hợp keyword, categoryId/categorySlug, minPrice/maxPrice.
- Public search luôn giới hạn sản phẩm `ACTIVE`; không làm lộ sản phẩm hidden.
- `minPrice <= maxPrice`, giá không âm, page size tối đa 100.
- Sort whitelist và thêm `id ASC` làm tie-breaker để phân trang ổn định.
- Không nối SQL string từ input; không triển khai Elasticsearch/Redis/Kafka.
- Migration V6 thêm PostgreSQL `pg_trgm` indexes cho lower name/SKU và composite category/status/price index.

## Phase 7 — Cart, Checkout và Orders

Phase 7 bổ sung các API yêu cầu JWT:

- `GET /api/v1/cart`
- `POST/PUT/DELETE /api/v1/cart/items[/{itemId}]`
- `DELETE /api/v1/cart`
- `POST /api/v1/checkout`
- `GET /api/v1/orders` và `GET /api/v1/orders/{id}`

Cart/checkout chỉ dùng dữ liệu user hiện tại từ JWT. Giá và tồn kho luôn đọc từ database; client không được quyết định `userId`, `unitPrice` hoặc `totalAmount`. Checkout dùng COD/`MOCK_OFFLINE`, transaction và atomic stock update để rollback khi thiếu hàng. `idempotencyKey` trong request tránh tạo đơn trùng tuần tự và unique `(user_id, checkout_key)` chặn duplicate database.

Địa chỉ thuộc user được tạo trong schema V7 và checkout snapshot recipient/phone/address vào order. Không triển khai payment thật, Redis, Kafka hoặc frontend UI.
Address CRUD chưa thuộc Phase 7; checkout yêu cầu `addressId` thuộc user hiện tại, được provision bởi user/address feature hoặc test fixture.

## Lộ trình

## Phase 8 — Frontend customer và Address API

Phase 8 đã bổ sung Address CRUD bảo vệ bằng JWT:

- `GET/POST /api/v1/addresses`, `PUT/DELETE /api/v1/addresses/{id}`.
- Mọi truy vấn địa chỉ đều giới hạn theo user hiện tại; checkout tiếp tục kiểm tra ownership của `addressId`.
- Frontend có các route `/`, `/login`, `/register`, `/profile`, `/products`, `/products/:id`, `/cart`, `/addresses`, `/checkout`, `/orders` và `/orders/:id`.
- Frontend dùng Axios + Vite proxy tới backend thật, không dùng mock data. JWT chỉ giữ trong memory của phiên trình duyệt, vì vậy reload trang sẽ yêu cầu đăng nhập lại; đây là lựa chọn an toàn hơn localStorage cho phạm vi demo hiện tại.
- Chạy frontend: `cd frontend; npm install; npm run dev`. Build: `npm run build`; kiểm tra lint: `npm run lint`.
- Chạy backend: `cd backend; .\\mvnw.cmd spring-boot:run`; API tại `http://localhost:8080`, Swagger tại `http://localhost:8080/swagger-ui.html`.
- E2E Playwright: cần khởi động PostgreSQL và backend với `JWT_SECRET` hợp lệ, sau đó chạy `cd frontend; npx playwright install chromium; npm run test:e2e`. Test dùng API/backend thật, tạo user test bằng UUID runtime, screenshot/trace/video chỉ lưu khi test thất bại. Xem report local bằng `npx playwright show-report playwright-report`.

Kết quả xác minh Phase 8 ngày 13/11/2026: `mvnw test` chạy 46 test, 0 failure, 0 error, `BUILD SUCCESS`, `MavenExit=0`; Address test xác minh trên PostgreSQL 16. `npm run build` pass; `npm run lint` exit 0 với 3 warning không chặn build. Playwright `npm run test:e2e` chạy 7/7 test PASS trên Chromium với backend/PostgreSQL thật; các negative check 401/403/400/422 cũng đã được xác minh. Artifact `playwright-report/` và `test-results/` được ignore, không commit.

Chạy từng phase theo thứ tự trong [prompts/](./prompts/). Chỉ bắt đầu Phase 2 sau khi xác nhận với người dùng.
