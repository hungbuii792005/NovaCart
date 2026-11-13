# Progress log

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway V1, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | 14 backend tests, frontend build, validation vi/en, enum, 404, CORS và OpenAPI runtime | — |
| 03 Database ERD | Hoàn tất | Flyway V2 trên PostgreSQL, JPA validate, 17 backend tests, repository/constraint integration tests | — |
| 04 User Auth | Hoàn tất | Flyway V3 PostgreSQL, authentication integration tests, JWT/401/403/role tests, `mvnw.cmd clean test` 24 tests | Chưa triển khai Phase 5 |

## Xác minh Phase 4 — 13/11/2026

- Đã kiểm tra UserEntity, schema V1/V2 và foundation trước khi code; không tạo Entity trùng và không sửa migration đã chạy.
- Migration mới [V3__add_roles_and_authentication.sql](../backend/src/main/resources/db/migration/V3__add_roles_and_authentication.sql) thêm `password_hash`, `roles`, `user_roles` và seed tên role CUSTOMER/ADMIN בלבד.
- Đăng ký public chỉ tạo role CUSTOMER; không có admin credential mặc định.
- BCrypt PasswordEncoder được dùng để lưu password hash.
- JWT access token stateless, hạn mặc định 900 giây, secret bắt buộc qua `JWT_SECRET` tối thiểu 32 ký tự.
- Endpoint auth: register, login, users/me; response DTO không chứa password hash hoặc secret.
- Invalid credential dùng thông báo chung, không tiết lộ email có tồn tại hay không.
- Security kiểm tra 401 khi thiếu/invalid/expired token và 403 khi CUSTOMER truy cập admin area.
- Flyway PostgreSQL thật hiện ở schema version 3; roles seed đủ CUSTOMER và ADMIN.
- Kết quả cuối: `Tests run: 24, Failures: 0, Errors: 0`, `BUILD SUCCESS`.
- Frontend không thay đổi nghiệp vụ; Phase 5 sẽ tích hợp auth UI sau khi được xác nhận.

Phase 4 hoàn thành. Không triển khai Phase 5 khi chưa có xác nhận của người dùng.
