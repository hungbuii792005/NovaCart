# API contract Phase 2

## Chuẩn response

Mọi API dùng:

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Service is healthy",
  "data": "UP",
  "timestamp": "2026-11-13T09:00:00Z"
}
```

## GET `/api/v1/health`

Trả `200 OK` với `code: SUCCESS` và `data: "UP"`.

## POST `/api/v1/foundation/validation-sample`

DTO mẫu dùng cho kiểm thử nền tảng, không phải module nghiệp vụ:

```json
{
  "name": "Alice",
  "email": "alice@example.com",
  "status": "ACTIVE",
  "contact": { "phone": "0123456789" }
}
```

Lỗi validation `400`:

```json
{
  "success": false,
  "code": "VALIDATION_ERROR",
  "message": "Thông tin request không hợp lệ",
  "data": {
    "email": "Email không đúng định dạng",
    "status": "Giá trị enum không hợp lệ"
  },
  "timestamp": "2026-11-13T09:00:00Z"
}
```

Các mã lỗi nền tảng:

| HTTP | Code | Ý nghĩa |
|---:|---|---|
| 400 | `VALIDATION_ERROR` | Body/field không hợp lệ |
| 400 | `MALFORMED_REQUEST` | JSON body sai định dạng |
| 404 | `RESOURCE_NOT_FOUND` | Không tìm thấy route/tài nguyên |
| 409 | `CONFLICT` | Xung đột dữ liệu |
| 422 | `BUSINESS_ERROR` | Vi phạm quy tắc nghiệp vụ |
| 500 | `INTERNAL_ERROR` | Lỗi không mong muốn, không lộ chi tiết |

Ngôn ngữ mặc định là tiếng Việt. Header `Accept-Language: en-US` trả message tiếng Anh; nếu không có bản dịch, hệ thống fallback về bundle mặc định.

Swagger UI: `http://localhost:8080/swagger-ui.html`.
