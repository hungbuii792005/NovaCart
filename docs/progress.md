# Progress log

| Phase | Trạng thái | Kiểm thử đã chạy | Còn lại |
|---|---|---|---|
| 00 Audit | Hoàn tất | Kiểm tra workspace, Java 17, Node/npm, Git, Docker và Maven Wrapper | Workspace chưa có Git repository để kiểm tra tracked files |
| 01 Bootstrap | Hoàn tất | Backend tests, frontend build, Docker Compose, PostgreSQL, Flyway, Health API, Swagger/OpenAPI, CORS và browser flow | — |
| 02 Foundation | Hoàn tất | `mvnw.cmd clean test`: 14 tests passed; frontend build; validation vi/en, enum, 404, CORS và OpenAPI runtime | Chưa triển khai Phase 3 |

## Xác minh Phase 2 — 13/11/2026

- `ApiResponse<T>` đã có `success`, `code`, `message`, `data`, `timestamp`; Health API giữ nguyên các field cũ và bổ sung `code`.
- `GlobalExceptionHandler` xử lý validation, malformed JSON, 404, resource not found, conflict, business exception và unexpected exception.
- Response lỗi không trả stack trace hoặc message exception nhạy cảm.
- DTO mẫu có `@NotBlank`, `@Email`, `@Size`, `@NotNull`, `@Valid`.
- `@ValidEnum` đã test giá trị hợp lệ, không hợp lệ và null.
- I18N có `messages_vi.properties`, `messages_en.properties` và `messages.properties`; locale mặc định vi, `Accept-Language: en-US` dùng English.
- CORS dùng `CORS_ALLOWED_ORIGINS`, methods/headers được giới hạn rõ ràng cho development.
- Swagger có API title/version/description, endpoint descriptions và response schema.
- Maven profiles `dev`, `test`, `prod` khớp với Spring profiles.
- Kết quả cuối: `Tests run: 14, Failures: 0, Errors: 0`, `BUILD SUCCESS`; `npm run build` PASS.

Phase 2 hoàn thành. Không triển khai Phase 3 khi chưa có xác nhận của người dùng.
