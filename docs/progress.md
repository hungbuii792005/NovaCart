# Progress log

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway V1, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | 14 backend tests, frontend build, validation vi/en, enum, 404, CORS và OpenAPI runtime | — |
| 03 Database ERD | Hoàn tất | Flyway V2 trên PostgreSQL, JPA validate, 17 backend tests, repository/constraint integration tests | — |
| 04 User Auth | Hoàn tất | Flyway V3 PostgreSQL, authentication integration tests, JWT/401/403/role tests, 24 tests | — |
| 05 Catalog CRUD | Hoàn tất | Flyway V4 PostgreSQL, 32 backend tests, service/controller/repository/constraint/pagination/security tests, frontend build | Chưa triển khai Phase 6 |

## Xác minh Phase 5 — 13/11/2026

- Đã kiểm tra Entity/Repository/foundation hiện có; không tạo trùng Category/Product/ProductImage.
- Schema thiếu SKU và unique category name nên tạo migration mới V4/V5, không sửa V1–V3.
- Category/Product DTO, Mapper, Service, Controller đã hoàn thành.
- Public GET; ADMIN-only POST/PUT/DELETE; anonymous write 401 và CUSTOMER write 403.
- Pagination page/size/sort có whitelist, size tối đa 100; không triển khai search/filter Phase 6.
- Product dùng BigDecimal, price/stock không âm, SKU/slug unique, image URL validate.
- Category đang có product không thể xóa; product đang trong cart không thể xóa.
- Product list batch-load images để tránh N+1; không trả JPA Entity trực tiếp.
- Repository có JPQL detail query và native latest-products query, đều được test.
- Flyway PostgreSQL thật hiện ở schema version 5; `ddl-auto=validate` pass.
- Kết quả cuối: `Tests run: 32, Failures: 0, Errors: 0`, `BUILD SUCCESS`.
- Frontend `npm run build`: PASS; không triển khai Cart, Checkout, Redis, Kafka hoặc Phase 6.

Phase 5 hoàn thành. Không triển khai Phase 6 khi chưa có xác nhận của người dùng.
