# Bộ sơ đồ phân tích và thiết kế NovaCart

Bộ tài liệu có **11 sơ đồ chính và 3 bản rút gọn**. Chọn SVG khi Word hỗ trợ ảnh vector. Chọn PNG khi cần tương thích với phiên bản Word hoặc phần mềm xuất PDF cũ. Dùng bản rút gọn trong nội dung chính khổ A4, và bản chi tiết cho phần phân tích hoặc phụ lục. Với sơ đồ tuần tự nhiều thành phần, có thể dùng trang ngang để chữ dễ đọc hơn.

## Danh mục hình

| Hình | Nội dung | Nguồn PlantUML | PNG | SVG | Vị trí đề xuất |
|---|---|---|---|---|---|
| 01 | Ca sử dụng tổng thể | [PUML](source/01-use-case.puml) | [PNG](png/01-use-case.png) | [SVG](svg/01-use-case.svg) | Chương phân tích yêu cầu |
| 02 | ERD chi tiết | [PUML](source/02-erd.puml) | [PNG](png/02-erd.png) | [SVG](svg/02-erd.svg) | Phụ lục dữ liệu |
| 02a | ERD rút gọn | [PUML](source/02-erd-overview.puml) | [PNG](png/02-erd-overview.png) | [SVG](svg/02-erd-overview.svg) | Chương thiết kế cơ sở dữ liệu |
| 03 | Kiến trúc tổng thể | [PUML](source/03-architecture.puml) | [PNG](png/03-architecture.png) | [SVG](svg/03-architecture.svg) | Chương thiết kế hệ thống |
| 04 | Hoạt động mua hàng | [PUML](source/04-shopping-activity.puml) | [PNG](png/04-shopping-activity.png) | [SVG](svg/04-shopping-activity.svg) | Mô tả chi tiết quy trình hoặc phụ lục |
| 04a | Hoạt động mua hàng rút gọn | [PUML](source/04-shopping-overview.puml) | [PNG](png/04-shopping-overview.png) | [SVG](svg/04-shopping-overview.svg) | Chương phân tích quy trình |
| 05 | Tuần tự đăng nhập và JWT | [PUML](source/05-auth-sequence.puml) | [PNG](png/05-auth-sequence.png) | [SVG](svg/05-auth-sequence.svg) | Mục xác thực và phân quyền |
| 06 | Tuần tự checkout chi tiết | [PUML](source/06-checkout-sequence.puml) | [PNG](png/06-checkout-sequence.png) | [SVG](svg/06-checkout-sequence.svg) | Phụ lục quy trình checkout |
| 06a | Tuần tự checkout rút gọn | [PUML](source/06-checkout-overview.puml) | [PNG](png/06-checkout-overview.png) | [SVG](svg/06-checkout-overview.svg) | Mục thiết kế checkout |
| 07 | Lớp nghiệp vụ | [PUML](source/07-class-diagram.puml) | [PNG](png/07-class-diagram.png) | [SVG](svg/07-class-diagram.svg) | Mục thiết kế lớp |
| 08 | Redis cache | [PUML](source/08-redis-cache.puml) | [PNG](png/08-redis-cache.png) | [SVG](svg/08-redis-cache.svg) | Mục cache và xử lý lỗi |
| 09 | Luồng sự kiện Kafka | [PUML](source/09-kafka-event.puml) | [PNG](png/09-kafka-event.png) | [SVG](svg/09-kafka-event.svg) | Mục tích hợp Kafka |
| 10 | Tuần tự gửi email | [PUML](source/10-email-sequence.puml) | [PNG](png/10-email-sequence.png) | [SVG](svg/10-email-sequence.svg) | Mục tích hợp SMTP |
| 11 | Triển khai local | [PUML](source/11-deployment.puml) | [PNG](png/11-deployment.png) | [SVG](svg/11-deployment.svg) | Chương triển khai |

- [Thuyết minh, chú thích hình và căn cứ mã nguồn](diagram-descriptions.md)
- [Từ điển dữ liệu đầy đủ](data-dictionary.md)

## Đối chiếu mã nguồn và PostgreSQL

- Đã đối chiếu 11 bảng nghiệp vụ, 72 cột, các PK/FK, ràng buộc và chỉ mục với PostgreSQL local 16.16 và migration V1–V7. Truy vấn metadata chạy trong transaction chỉ đọc. Schema `public` còn có `schema_metadata` và `flyway_schema_history` phục vụ quản lý kỹ thuật.
- Một user có tối đa một cart. User có thể có nhiều địa chỉ và đơn. Quan hệ nhiều–nhiều giữa user và role đi qua `user_roles`. Một category có nhiều product, product có nhiều ảnh. Mỗi cart hoặc order có nhiều dòng. `order_items.product_id` có thể NULL, còn tên và giá tại thời điểm mua vẫn được lưu.
- [ERD Phase 3](../database-erd.md) có phần minh họa đặt `sku` dưới `categories`. V4 và metadata xác nhận `sku` thuộc `products`. `roles`, `user_roles`, `addresses` và `orders.checkout_key` được thể hiện theo V3 và V7.
- Tóm tắt các phase đầu mô tả checkout trước khi tích hợp dịch vụ ngoài. Hình 06, 08, 09 và 10 thể hiện mã hiện tại, gồm invalidation, email và sự kiện Kafka sau commit.
- Hình triển khai đi theo `docs/demo-guide.md` và Compose. Đã kiểm tra bốn container `healthy`, các cổng publish và mạng `infra_default` của project hiện tại. Tên mạng mặc định thay đổi theo tên project Compose.

## Phạm vi nghiệp vụ

- Hình ca sử dụng thể hiện thao tác qua giao diện. API giỏ, địa chỉ, checkout và đơn yêu cầu người dùng đã xác thực, rồi kiểm tra tài nguyên theo chủ sở hữu. Đường ghi category/product và `/admin/**` yêu cầu quyền ADMIN.
- Mục Users của quản trị viên chỉ đọc. Luồng checkout trên website dùng COD. JWT của frontend nằm trong memory. Các hình không bao gồm quy trình cấp quyền qua giao diện, thanh toán trực tuyến hay refresh token.
- Khâu kiểm tra môi trường trong đợt lập sơ đồ gồm schema PostgreSQL và trạng thái Compose. Các bước sử dụng frontend, JWT, callback, SMTP và Kafka được đối chiếu tĩnh với source và test lưu trong repository.

## Kết quả render

- PlantUML kiểm tra cú pháp và xuất thành công 14/14 hình ở cả hai định dạng. Đã mở các ảnh để rà dấu tiếng Việt, ranh giới và đường nối, rồi kiểm tra lại các hình đã chỉnh bố cục.
- Các bản PNG xuất có ghi mật độ 300 DPI. ERD rút gọn là 1806 × 2166 px, ERD chi tiết là 3069 × 4120 px. SVG giữ hình vector để phóng đại.
- 11 phần thuyết minh có độ dài từ 197 đến 244 từ theo cách đếm khoảng trắng, gồm cả tiêu đề và căn cứ.

## Xuất lại ảnh bằng PlantUML

Đã dùng PlantUML 1.2025.4 với Java 17. Có thể đặt đường dẫn đến JAR di động trong biến `$jar`, rồi chạy từ thư mục gốc:

```powershell
$jar = Join-Path $env:TEMP 'novacart-diagram-render/plantuml-1.2025.4.jar'
java -DPLANTUML_LIMIT_SIZE=8192 -jar $jar -charset UTF-8 -failfast2 -tsvg -o ../svg docs/diagrams/source
java -Xmx1400m -DPLANTUML_LIMIT_SIZE=8192 -jar $jar -charset UTF-8 -failfast2 -tpng '-Sdpi=300' -o ../png docs/diagrams/source
```

`-o` được PlantUML tính theo thư mục chứa file nguồn. Tùy chọn `-Sdpi=300` tạo độ phân giải tương ứng. Các PNG trong bộ tài liệu đã được ghi thêm metadata mật độ để Word nhận đúng kích thước vật lý. Các lệnh xuất tài liệu độc lập với quá trình build ứng dụng.
