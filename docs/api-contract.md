# API contract Phase 2

## Phase 12 — Kafka event contract

Topic: `order.created`.

```json
{
  "eventId": "uuid",
  "eventType": "ORDER_CREATED",
  "version": 1,
  "orderId": 123,
  "occurredAt": "2026-11-13T12:00:00Z"
}
```

Event được publish sau database commit; Consumer chỉ ghi log. Kafka disabled/failure không làm rollback đơn hàng.

## Phase 11 — Cache behavior

`GET /api/v1/products/{id}` dùng Redis cache phụ với key `product-detail::{id}` và TTL mặc định 600 giây. Response API không thay đổi. Khi Redis unavailable, `CacheErrorHandler` bỏ qua lỗi cache và service đọc PostgreSQL. Cache bị evict sau commit khi Admin thay đổi product hoặc category.

## Phase 9 — Admin API

Các endpoint sau yêu cầu `Authorization: Bearer <ADMIN_TOKEN>`:

```text
GET   /api/v1/admin/dashboard
GET   /api/v1/admin/products?page=0&size=20&status=ACTIVE
GET   /api/v1/admin/orders?page=0&size=20&status=PENDING
GET   /api/v1/admin/orders/{id}
PATCH /api/v1/admin/orders/{id}/status
GET   /api/v1/admin/users?keyword=alice&page=0&size=20
```

Request cập nhật trạng thái: `{ "status": "CONFIRMED" }`. Backend kiểm soát state transition, không nhận total/userId từ client và trả `403` cho CUSTOMER.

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

## Authentication Phase 4

### POST `/api/v1/auth/register`

Request:

```json
{
  "email": "alice@example.com",
  "password": "Password123!",
  "displayName": "Alice"
}
```

Public registration always returns role `CUSTOMER`; request không có field role.

### POST `/api/v1/auth/login`

```json
{
  "email": "alice@example.com",
  "password": "Password123!"
}
```

Success response không chứa password hash:

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Login succeeded",
  "data": {
    "accessToken": "<jwt>",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "user": {
      "id": 1,
      "email": "alice@example.com",
      "displayName": "Alice",
      "status": "ACTIVE",
      "roles": ["CUSTOMER"]
    }
  },
  "timestamp": "2026-11-13T10:00:00Z"
}
```

### GET `/api/v1/users/me`

Header: `Authorization: Bearer <accessToken>`.

Không có token hoặc token hết hạn trả `401 UNAUTHORIZED`; CUSTOMER truy cập `/api/v1/admin/**` trả `403 FORBIDDEN`.

Refresh token chưa thuộc phạm vi Phase 4; client đăng nhập lại khi access token hết hạn.

## Category/Product Phase 5

Public read:

- `GET /api/v1/categories?page=0&size=20&sort=createdAt,DESC`
- `GET /api/v1/categories/{id}`
- `GET /api/v1/products?page=0&size=20&sort=name,ASC`
- `GET /api/v1/products/{id}`

Admin write dùng header `Authorization: Bearer <admin-token>`:

- `POST/PUT/DELETE /api/v1/categories[/{id}]`
- `POST/PUT/DELETE /api/v1/products[/{id}]`

Pagination response:

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Products retrieved",
  "data": {
    "content": [],
    "page": 0,
    "size": 20,
    "totalElements": 0,
    "totalPages": 0,
    "sort": ["createdAt,DESC"]
  },
  "timestamp": "2026-11-13T10:00:00Z"
}
```

Invalid sort trả `422 BUSINESS_ERROR`; anonymous write trả `401 UNAUTHORIZED`; CUSTOMER write trả `403 FORBIDDEN`. Category đang có product trả `409 CONFLICT` và không bị xóa.

GET chi tiết sản phẩm công khai trả `404 RESOURCE_NOT_FOUND` cho sản phẩm `INACTIVE`. ADMIN vẫn truy vấn sản phẩm này qua `GET /api/v1/admin/products`.

Trong PUT sản phẩm, bỏ trường `images` hoặc gửi `null` để giữ nguyên ảnh hiện tại. Gửi mảng ảnh để thay thế, hoặc `[]` để xóa toàn bộ. Mỗi `imageUrl` nhận URL HTTP(S) hoặc đường dẫn nội bộ trong `/products/`. Ví dụ `{ "imageUrl": "/products/catalog/desk-lamp.webp", "altText": "Đèn bàn LED", "sortOrder": 0 }`. Đường dẫn ngoài hai định dạng này trả `400 VALIDATION_ERROR`.

Bộ lọc catalog trên website chỉ đưa vào danh mục `ACTIVE`. Trang Admin vẫn hiển thị cả hai trạng thái và cập nhật qua `PUT /api/v1/categories/{id}`.

## Product Search/Filter Phase 6

Mở rộng endpoint hiện có:

```text
GET /api/v1/products?keyword=phone&categoryId=1&categorySlug=electronics&minPrice=100&maxPrice=1000&status=ACTIVE&page=0&size=20&sort=price,ASC
```

Query parameters đều optional:

| Parameter | Ý nghĩa |
|---|---|
| `keyword` | Tìm không phân biệt hoa thường trong product name/SKU; whitespace rỗng được bỏ qua |
| `categoryId` | Lọc theo category ID; category không tồn tại trả 404 |
| `categorySlug` | Lọc theo category slug; category không tồn tại trả 404 |
| `minPrice`/`maxPrice` | Khoảng giá không âm, `minPrice <= maxPrice` |
| `status` | Public chỉ cho phép `ACTIVE`; mặc định ACTIVE |
| `page`/`size` | Pagination; size tối đa 100 |
| `sort` | Whitelist field + ASC/DESC, có id tie-breaker |

Search dùng JPA Specification/Criteria predicates, không nối SQL. Response giữ nguyên metadata `content`, `page`, `size`, `totalElements`, `totalPages`, `sort` của Phase 5.

## Cart/Checkout/Orders Phase 7

### Cart

- `GET /api/v1/cart`
- `POST /api/v1/cart/items` body `{ "productId": 1, "quantity": 2 }`
- `PUT /api/v1/cart/items/{itemId}` body `{ "quantity": 3 }`
- `DELETE /api/v1/cart/items/{itemId}`
- `DELETE /api/v1/cart`

Tất cả yêu cầu `Authorization: Bearer <customer-token>` và truy vấn theo user trong token.

### POST `/api/v1/checkout`

Request:

```json
{
  "addressId": 10,
  "paymentMethod": "COD",
  "idempotencyKey": "checkout-2026-0001"
}
```

Gửi lại cùng `idempotencyKey` cho khách hàng đã checkout thành công trả lại cùng đơn (HTTP 201). Nếu hai yêu cầu dùng key khác nhau cùng checkout một giỏ, yêu cầu sau nhận HTTP 422 khi giỏ đã được xử lý.

Response order snapshot:

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Checkout succeeded",
  "data": {
    "id": 12,
    "status": "PENDING",
    "paymentMethod": "COD",
    "subtotal": 250000.00,
    "totalAmount": 250000.00,
    "shippingRecipient": "Alice",
    "shippingPhone": "0123456789",
    "shippingAddress": "1 Test Street",
    "checkoutKey": "checkout-2026-0001",
    "items": [{ "productName": "Device", "unitPrice": 125000.00, "quantity": 2, "lineTotal": 250000.00 }]
  },
  "timestamp": "2026-11-13T10:00:00Z"
}
```

### Orders

- `GET /api/v1/orders`: chỉ danh sách order của user hiện tại.
- `GET /api/v1/orders/{id}`: order không thuộc user trả `404 RESOURCE_NOT_FOUND`.
- Empty cart, address ownership failure hoặc insufficient stock trả lỗi chuẩn và transaction rollback.
## Phase 8 — Address và frontend customer

Address API yêu cầu Bearer JWT và luôn lấy user từ security context:

```text
GET    /api/v1/addresses
POST   /api/v1/addresses
PUT    /api/v1/addresses/{id}
DELETE /api/v1/addresses/{id}
```

Request tạo/cập nhật: `{ "label": "Nhà", "recipient": "Nguyen Van A", "phone": "0900000000", "addressLine": "...", "defaultAddress": true }`.

`phone` có từ 7 đến 15 chữ số, cho phép dấu cộng đầu số, khoảng trắng, ngoặc, dấu chấm và gạch nối. Số điện thoại sai định dạng trả `400 VALIDATION_ERROR` với chi tiết tại `data.phone`.
Frontend tích hợp auth, catalog/search/filter, cart, address, checkout và order bằng Axios qua Vite proxy `/api`; không dùng mock API.
