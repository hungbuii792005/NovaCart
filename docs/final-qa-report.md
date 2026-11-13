# Final QA Report — Ecommerce Fullstack

Ngày kiểm thử: 13/11/2026

## 1. Môi trường

- Java 17.0.11, Spring Boot 3.5.7, Maven Wrapper 3.10.0.
- PostgreSQL 16, Flyway schema version 7.
- React/TypeScript/Vite, Playwright Chromium.
- Docker Compose: PostgreSQL, Redis 7.4-alpine, Mailpit v1.27, Kafka KRaft `apache/kafka:3.9.1`.
- Các service đều healthy; database, mail, Redis và Kafka bind localhost.

## 2. Traceability matrix

| Requirement | File/API | Test/evidence | Status |
|---|---|---|---|
| Health/API foundation | `/api/v1/health` | HTTP 200, Maven tests | PASS |
| Authentication/JWT/roles | `SecurityConfig`, auth tests | JWT/401/403/role tests | PASS |
| Product/category CRUD | Product/Category controllers | Catalog tests, Admin E2E | PASS |
| Search/filter/pagination | `/api/v1/products` | Search integration + Playwright | PASS |
| Cart/checkout/stock | Checkout service | Checkout tests + E2E | PASS |
| Customer orders/ownership | `/api/v1/orders/**` | Integration tests + E2E | PASS |
| Admin dashboard | `/api/v1/admin/dashboard` | AdminIntegrationTest + E2E | PASS |
| Email after commit | `OrderEmailListener`, Mailpit | Unit/transaction/SMTP integration | PASS |
| Redis product cache | `RedisCacheConfig`, ProductService | Hit/TTL/evict + fallback | PASS |
| Kafka order event | Producer/Consumer | Real Kafka integration | PASS |
| Durable event delivery | Not implemented by scope | No Outbox/retry worker | LIMITED |

## 3. Kết quả kiểm thử

```text
.\mvnw.cmd clean test
Tests run: 63
Failures: 0
Errors: 0
Skipped: 5 (conditional external-service integration tests)
BUILD SUCCESS
```

Các integration test external service đã được chạy riêng với service thật:

- Mailpit SMTP: PASS.
- Redis: PASS, gồm TTL/invalidation và fallback khi Redis dừng.
- Kafka: PASS, gồm broker/topic/producer/consumer và transaction boundary.

```text
npm run build  -> PASS, Exit=0
npm run lint   -> PASS, Exit=0
npm run test:e2e -> 9 passed, Exit=0
```

## 4. Infrastructure/API QA

- `docker compose config --quiet`: PASS.
- PostgreSQL, Redis, Kafka và Mailpit: healthy.
- `GET /api/v1/health`: HTTP 200.
- `/swagger-ui.html`: HTTP 200.
- `/v3/api-docs`: HTTP 200.
- Flyway: schema version 7, không có migration pending.

## 5. Security QA

- Không có `.env` thật trong Git; chỉ có `.env.example`.
- Không phát hiện JWT, SMTP, Kafka hoặc ADMIN credential runtime trong source.
- Public registration không thể tự gán ADMIN.
- Admin API yêu cầu `ROLE_ADMIN` ở backend.
- Customer order/address được kiểm tra ownership.
- Không trả stack trace cho client.
- Product search dùng JPA Specification, không nối SQL input.
- Redis/Kafka/Mailpit/PostgreSQL bind localhost trong Docker Compose.

## 6. Findings

### CRITICAL

Không phát hiện.

### HIGH

Không phát hiện.

### MEDIUM

- Kafka và email dùng after-commit, chưa có Transactional Outbox/retry bền vững; process crash sau commit có thể làm mất external event/email.
- JWT cố ý memory-only; reload browser yêu cầu đăng nhập lại.

### LOW

- Lint còn warning style/Fast Refresh.
- External integration test cần Docker và environment flag.
- Test tạo dữ liệu nhận diện được trong PostgreSQL; không xóa dữ liệu hiện có.

## 7. Kết luận

Final QA status: **Hoàn tất có giới hạn**. Các luồng chính đã có bằng chứng test thật; các giới hạn còn lại là Outbox/retry, persistent browser session và distributed topology production.
