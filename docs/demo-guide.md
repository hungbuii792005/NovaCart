# Demo Guide — Ecommerce Fullstack (5–10 phút)

## 1. Khởi động

```powershell
docker compose -f infra/docker-compose.yml up -d
docker compose -f infra/docker-compose.yml ps
```

Chạy backend với `JWT_SECRET` runtime. Nếu demo Kafka, đặt `KAFKA_ENABLED=true`; không ghi secret thật vào file hoặc slide.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Terminal khác:

```powershell
cd frontend
npm run dev
```

URLs:

- Frontend: http://localhost:5173
- Swagger: http://localhost:8080/swagger-ui.html
- Mailpit: http://localhost:8025

## 2. Customer flow

1. Đăng ký CUSTOMER demo.
2. Đăng nhập.
3. Xem/search/filter sản phẩm.
4. Thêm sản phẩm vào cart và cập nhật quantity.
5. Tạo/chọn địa chỉ giao hàng.
6. Checkout COD.
7. Mở Mailpit xem email xác nhận HTML.
8. Xem Order history/detail.

### Nạp catalog demo

Sau khi PostgreSQL đã chạy và backend đã áp dụng Flyway, chạy lệnh sau từ thư mục gốc trong PowerShell. Script nạp dữ liệu vào database local mặc định `ecommerce`. SKU và slug hiện có được giữ lại khi chạy lại.

```powershell
$OutputEncoding = New-Object System.Text.UTF8Encoding($false)
Get-Content infra/demo-catalog.sql -Raw -Encoding UTF8 |
  docker --context desktop-linux compose -f infra/docker-compose.yml exec -T postgres psql -U ecommerce -d ecommerce -v ON_ERROR_STOP=1
```

Tại **Admin → Products**, bấm **Sửa** để đổi đường dẫn hoặc mô tả ảnh, hoặc dùng **Thêm ảnh** để thêm dòng. Ảnh đầu tiên hiển thị trên card và trang chi tiết. Tại **Admin → Categories**, đổi trạng thái để điều chỉnh danh mục xuất hiện trong bộ lọc.

## 3. Redis demo

```powershell
redis-cli -h 127.0.0.1 -p 6379 KEYS "product-detail::*"
redis-cli -h 127.0.0.1 -p 6379 TTL "product-detail::<id>"
```

Gọi product detail hai lần, sau đó Admin update product để minh họa cache eviction. PostgreSQL vẫn là nguồn dữ liệu chính.

## 4. Kafka demo

```powershell
$env:KAFKA_ENABLED="true"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
docker exec ecommerce-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

Sau checkout, backend log có producer/consumer với `eventId`, `eventType=ORDER_CREATED`, `orderId`. Event chỉ publish sau database commit.

## 5. Admin demo

1. Dev-only provisioning bằng `APP_ADMIN_PROVISIONING_ENABLED=true` và credentials runtime.
2. Đăng nhập tại `/login`.
3. Mở `/admin`.
4. Demo Dashboard, Products, Categories, Orders, Users.
5. Chuyển trạng thái Order theo transition hợp lệ.
6. Đăng nhập CUSTOMER và thử `/admin` để minh họa 403.

## 6. Chạy kiểm thử

```powershell
cd backend
.\mvnw.cmd clean test

cd ..\frontend
npm run build
npm run lint
npm run test:e2e
```

Integration flags: `RUN_SMTP_INTEGRATION=true`, `RUN_REDIS_INTEGRATION=true`, `RUN_KAFKA_INTEGRATION=true`.

## 7. Giới hạn cần trình bày

- Không có Transactional Outbox/retry bền vững cho email/Kafka.
- JWT memory-only trong phạm vi đồ án.
- Redis/Kafka là single-node development services.
- Không có payment online thật, Kafka Cluster, Redis Cluster hoặc microservices.
