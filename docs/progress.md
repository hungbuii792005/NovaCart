# Progress log

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway V1, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | 14 backend tests, frontend build, validation vi/en, enum, 404, CORS và OpenAPI runtime | — |
| 03 Database ERD | Hoàn tất | Flyway V2 trên PostgreSQL, JPA validate, 17 backend tests, repository/constraint integration tests | Chưa triển khai Phase 4 |

## Xác minh Phase 3 — 13/11/2026

- Đã kiểm tra trước khi sửa: chưa có Entity/Repository; V1 chỉ tạo `schema_metadata`.
- Đã tạo ERD/Data Dictionary tại [database-erd.md](./database-erd.md).
- Migration mới [V2__create_ecommerce_core_schema.sql](../backend/src/main/resources/db/migration/V2__create_ecommerce_core_schema.sql) không sửa V1.
- Flyway trên PostgreSQL thật: validate 2 migrations, áp dụng V2 thành công, schema version hiện tại là 2.
- Hibernate `ddl-auto=validate` khởi động thành công với 8 JPA repositories.
- Integration tests kiểm tra bảng, quan hệ repository, unique slug và rollback transaction.
- Kết quả cuối: `Tests run: 17, Failures: 0, Errors: 0`, `BUILD SUCCESS`.
- Không tạo controller/service nghiệp vụ; không triển khai authentication, roles, addresses, CRUD, cart hoặc checkout.

Phase 3 hoàn thành. Không triển khai Phase 4 khi chưa có xác nhận của người dùng.
