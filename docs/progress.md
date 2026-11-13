# Progress log

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway V1, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | 14 backend tests, frontend build, validation vi/en, enum, 404, CORS và OpenAPI runtime | — |
| 03 Database ERD | Hoàn tất | Flyway V2 trên PostgreSQL, JPA validate, 17 backend tests, repository/constraint integration tests | — |
| 04 User Auth | Hoàn tất | Flyway V3 PostgreSQL, authentication integration tests, JWT/401/403/role tests, 24 tests | — |
| 05 Catalog CRUD | Hoàn tất | Flyway V4/V5 PostgreSQL, 32 backend tests, service/controller/repository/constraint/pagination/security tests, frontend build | — |
| 06 Search/Filter | Hoàn tất | Flyway V6 PostgreSQL, Specification integration tests, 38 backend tests, frontend build, SQL-like input/security visibility checks | Chưa triển khai Phase 7 |

## Xác minh Phase 6 — 13/11/2026

- Đã kiểm tra Product Entity/Category Entity/Repository/Service/Controller và mở rộng API hiện có, không tạo API trùng.
- `ProductSpecification` dùng Spring Data JPA Specification/Criteria cho keyword, categoryId/categorySlug, price range và status.
- Keyword không phân biệt hoa thường; whitespace rỗng bỏ qua; input SQL-like được bind như giá trị, không nối SQL.
- Public search luôn thêm `status = ACTIVE`; sản phẩm INACTIVE không xuất hiện.
- Category không tồn tại trả 404; giá âm hoặc range ngược trả 422; sort/page size dùng whitelist/giới hạn.
- Pagination thêm `id ASC` tie-breaker để kết quả ổn định khi trùng giá/tên.
- Migration mới [V6__add_product_search_indexes.sql](../backend/src/main/resources/db/migration/V6__add_product_search_indexes.sql) tạo `pg_trgm` lower-name/SKU indexes và composite category/status/price index.
- PostgreSQL thật đã validate và áp dụng Flyway đến schema version 6; V5 expression index không bị sửa.
- H2 test profile target V4 để không che giấu PostgreSQL V5/V6; search integration test chạy profile dev trên PostgreSQL thật.
- Kết quả cuối: `Tests run: 38, Failures: 0, Errors: 0`, `MavenExit=0`; `npm run build` PASS.
- Không triển khai Cart, Checkout, Redis, Kafka, Frontend UI hoặc Phase 7.

Phase 6 hoàn thành. Không triển khai Phase 7 khi chưa có xác nhận của người dùng.
