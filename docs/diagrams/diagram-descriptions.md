# Thuyết minh bộ sơ đồ phân tích và thiết kế NovaCart

Các hình mô tả phiên bản trong workspace sau Phase 13. Đường dẫn Java rút gọn trong phần căn cứ bắt đầu từ `backend/src/main/java/com/ecommerce/`.

## 01. Sơ đồ ca sử dụng tổng thể hệ thống

**Mục đích và phạm vi.** Sơ đồ xác định các tác nhân và chức năng họ được sử dụng. Khách vãng lai có thể xem catalog, xem chi tiết sản phẩm, tìm kiếm, lọc và đăng ký hoặc đăng nhập. Sau khi xác thực, khách hàng sử dụng giỏ, địa chỉ giao hàng, checkout COD và phạm vi đơn của chính mình. Quản trị viên xem Dashboard, quản lý danh mục, sản phẩm và đơn, đồng thời có thể xem danh sách người dùng.

**Quan hệ và ý nghĩa.** Tìm kiếm và lọc là hành vi tùy chọn khi xem catalog, vì vậy hướng quan hệ `extend` đi từ hành vi mở rộng về ca sử dụng cơ sở. Kiểm tra địa chỉ và tồn kho là phần bắt buộc của một lượt tạo đơn mới, được thể hiện bằng `include`. Thay đổi trạng thái là một thao tác tùy chọn khi quản trị viên xem chi tiết đơn và chỉ được thực hiện nếu trạng thái hiện tại cho phép. Backend kiểm tra role và kiểm tra tài nguyên thuộc đúng khách hàng.

**Giới hạn và vị trí.** Mục Users của Admin là truy vấn chỉ đọc. Nên đặt hình ở chương phân tích yêu cầu, trước phần mô tả chi tiết luồng mua hàng.

**Chú thích hình.** Hình 01. Các ca sử dụng của khách vãng lai, khách hàng và quản trị viên.

**Căn cứ.** `frontend/src/App.tsx`, `frontend/src/pages/AdminPages.tsx`, `auth/security/SecurityConfig.java`, `product/controller/ProductController.java`, `category/controller/CategoryController.java`, `admin/controller/AdminController.java`, `order/controller/CheckoutController.java`.

## 02. Sơ đồ thực thể liên kết cơ sở dữ liệu

**Mục đích và thành phần.** ERD mô tả 11 bảng nghiệp vụ và cơ chế liên kết dữ liệu trong PostgreSQL. Ký pháp Crow’s Foot phân biệt đối tượng bắt buộc với đối tượng tùy chọn. Bản chi tiết liệt kê cột, kiểu và các dấu PK, FK, UQ. Từ điển dữ liệu ghi đầy đủ tên ràng buộc, mặc định và điều kiện theo bảng. Bản rút gọn giữ các khóa để có thể trình bày quan hệ trên một trang Word.

**Quan hệ và ý nghĩa.** Mỗi người dùng có tối đa một giỏ vì `carts.user_id` duy nhất. Người dùng có thể có nhiều địa chỉ và nhiều đơn. `user_roles` là bảng nối nhiều–nhiều giữa người dùng và vai trò. Danh mục có nhiều sản phẩm, sản phẩm có nhiều ảnh. Chi tiết đơn giữ snapshot tên và giá. Khóa ngoại sản phẩm trong `order_items` có thể NULL, nên lịch sử còn đọc được khi sản phẩm bị xóa.

**Giới hạn và vị trí.** Hai bảng kỹ thuật `schema_metadata` và `flyway_schema_history` được ghi trong tài liệu đối chiếu. Nên đặt bản rút gọn trong chương thiết kế dữ liệu, bản chi tiết và từ điển trong phụ lục.

**Chú thích hình.** Hình 02. Các bảng nghiệp vụ của PostgreSQL và quan hệ khóa ngoại.

**Căn cứ.** `backend/src/main/resources/db/migration/V1__create_schema_metadata.sql` đến `V7__add_addresses_and_checkout_idempotency.sql`, các package `entity/` thuộc user, category, product, cart và order, metadata schema `public` PostgreSQL.

## 03. Sơ đồ kiến trúc tổng thể hệ thống

**Mục đích và thành phần.** Sơ đồ mô tả kiến trúc logic của NovaCart. Trình duyệt khách hàng và quản trị viên dùng cùng ứng dụng React. Frontend gọi REST API bằng Axios và dùng React Router để tổ chức các trang. Spring Boot triển khai một modular monolith với các module nghiệp vụ. Spring Security và JWT kiểm tra request ở đầu vào, Controller tiếp nhận dữ liệu, Service xử lý nghiệp vụ và Repository làm việc với PostgreSQL.

**Luồng xử lý và ý nghĩa.** PostgreSQL là nguồn dữ liệu chính cho tài khoản, catalog, giỏ và đơn. Spring Cache dùng Redis như lớp đọc phụ cho chi tiết sản phẩm. Khi checkout đã commit, các listener xử lý việc vô hiệu cache và phân phối tác vụ gửi thông báo. Spring Mail lấy nội dung từ Thymeleaf rồi chuyển qua SMTP. Spring Kafka phát và nhận bản ghi trên topic `order.created`. Redis và Kafka có vai trò riêng với database và với phần xác thực.

**Giới hạn và vị trí.** Hình thể hiện trách nhiệm logic. Việc đặt Vite và JVM trên host, cùng cổng của các container, được chi tiết hóa ở Hình 11. Nên đặt hình ở đầu chương thiết kế kiến trúc.

**Chú thích hình.** Hình 03. Kiến trúc modular monolith và các dịch vụ hỗ trợ của NovaCart.

**Căn cứ.** `frontend/src/api/client.ts`, `frontend/src/App.tsx`, `auth/security/SecurityConfig.java`, `common/cache/RedisCacheConfig.java`, `order/service/CheckoutServiceImpl.java`, `backend/src/main/resources/application.yml`, `infra/docker-compose.yml`.

## 04. Sơ đồ hoạt động quy trình mua hàng

**Mục đích và thành phần.** Hình mô tả quá trình mua hàng từ góc nhìn khách hàng, từ lúc tìm sản phẩm đến khi mở đơn đã tạo. Khách vào catalog, có thể xem trang chi tiết rồi quay về danh sách để bấm Thêm. Với khách vãng lai, nút này đưa sang đăng nhập. Đăng nhập thành công điều hướng về trang chủ, sau đó khách vào lại catalog để thêm sản phẩm.

**Luồng và ý nghĩa.** Khi API thêm giỏ từ chối sản phẩm hoặc số lượng, giao diện báo lỗi. Giỏ trống không hiển thị đường dẫn tiếp tục đặt hàng. Khi có hàng, khách vào checkout, chọn địa chỉ đã lưu hoặc mở mục địa chỉ để tạo địa chỉ và quay lại. Sau khi bấm Đặt hàng COD, backend xác thực và kiểm tra request. Trong transaction, backend xác nhận địa chỉ thuộc khách, giỏ còn hàng và tồn đủ. Nếu thành công, giao diện mở chi tiết đơn. Nếu thất bại, hệ thống báo lỗi, và các ghi đang dở được rollback khi đã mở transaction.

**Giới hạn và vị trí.** Hình mô tả COD trên website. Nên đặt trong phần đặc tả quy trình nghiệp vụ.

**Chú thích hình.** Hình 04. Quy trình mua hàng và các quyết định trong checkout.

**Căn cứ.** `frontend/src/pages/AuthPages.tsx`, `frontend/src/pages/CatalogPages.tsx`, `frontend/src/pages/CommercePages.tsx`, `frontend/src/pages/AddressPage.tsx`, `order/controller/CheckoutController.java`, `order/service/CheckoutServiceImpl.java`.

## 05. Sơ đồ tuần tự đăng nhập và xác thực JWT

**Mục đích và thành phần.** Sơ đồ giải thích hai giai đoạn là cấp JWT khi đăng nhập và xác minh JWT khi gọi API bảo vệ. Người dùng nhập email và mật khẩu trên React. `AuthController` chuyển DTO đã kiểm tra cho `AuthenticationService`. Service gọi `AuthenticationManager`, còn Spring Security dùng `CustomUserDetailsService` và `UserRepository` để đọc tài khoản từ PostgreSQL.

**Luồng và ý nghĩa.** DAO provider kiểm tra mật khẩu bằng BCrypt. Nhánh sai thông tin đăng nhập trả HTTP 401. Nhánh hợp lệ gọi `JwtService` để tạo token đã ký, trong đó subject là email. Frontend giữ access token trong memory và Axios gắn header Bearer cho các request tiếp theo. Bộ lọc JWT xác minh token, tải quyền hiện tại của người dùng và thiết lập Security Context. Ví dụ gọi Dashboard minh họa khác biệt giữa 401 khi thiếu xác thực và 403 khi tài khoản hợp lệ nhưng thiếu quyền ADMIN.

**Giới hạn và vị trí.** Token mặc định có thời hạn 900 giây. Reload cần đăng nhập lại. Hình nên đặt trong mục thiết kế xác thực và phân quyền.

**Chú thích hình.** Hình 05. Trao đổi thông tin đăng nhập và sử dụng JWT cho API bảo vệ.

**Căn cứ.** `auth/controller/AuthController.java`, `auth/service/AuthenticationService.java`, `auth/security/SecurityConfig.java`, `auth/security/JwtService.java`, `auth/security/JwtAuthenticationFilter.java`, `auth/security/CustomUserDetailsService.java`, `frontend/src/auth/AuthContext.tsx`, `frontend/src/api/client.ts`.

## 06. Sơ đồ tuần tự xử lý đặt hàng

**Mục đích và thành phần.** Hình tập trung vào `CheckoutServiceImpl`, các repository và ranh giới transaction. Request chứa địa chỉ, phương thức thanh toán và khóa idempotency. Spring Security và validation chạy trước khi gọi service. Service mở transaction và lấy khóa ghi dòng người dùng. Khóa này cũng được dùng trong thao tác giỏ để tránh xử lý đồng thời cùng một giỏ.

**Luồng và ý nghĩa.** Service tra đơn theo cặp người dùng và khóa checkout. Nếu đã có đơn, trả lại dữ liệu cũ. Với lượt mới, service kiểm tra địa chỉ theo chủ sở hữu rồi đọc các dòng giỏ theo ID sản phẩm. Mỗi dòng cần sản phẩm ACTIVE và lệnh trừ tồn phải cập nhật đúng một bản ghi. Giá do backend đọc và nhân bằng `BigDecimal`. Sau đó service lưu đơn, chi tiết cùng snapshot, xóa dòng trong giỏ và phát sự kiện nội bộ. Nếu địa chỉ, giỏ hoặc tồn kho không đạt, transaction rollback.

**Giới hạn và vị trí.** Listener chỉ được xử lý sau commit. Tác vụ email và Kafka chạy nền và có thể hoàn tất theo thứ tự khác nhau. Đặt hình ở mục thiết kế checkout.

**Chú thích hình.** Hình 06. Trình tự checkout, chống trùng và bảo toàn tồn kho.

**Căn cứ.** `order/controller/CheckoutController.java`, `order/service/CheckoutServiceImpl.java`, `cart/service/CartServiceImpl.java`, `user/repository/UserRepository.java`, `user/repository/AddressRepository.java`, `cart/repository/CartItemRepository.java`, `product/repository/ProductRepository.java`, `order/repository/OrderRepository.java`.

## 07. Sơ đồ lớp các thành phần nghiệp vụ chính

**Mục đích và thành phần.** Hình mô tả mười entity Java nghiệp vụ và các kiểu dữ liệu quan trọng. Tên lớp và tên thuộc tính lấy từ source, ví dụ `ProductEntity.stock` là `Integer`, `ProductEntity.price` là `BigDecimal` và `AddressEntity.defaultAddress` là `boolean`. Hình ưu tiên nhận diện quan hệ và bội số để phục vụ phần thiết kế hướng đối tượng.

**Quan hệ và ý nghĩa.** `UserEntity` gắn với `RoleEntity` bằng nhiều–nhiều, còn `CartEntity` tham chiếu đúng một chủ giỏ. `OrderEntity` và `AddressEntity` có liên kết riêng với người dùng. `OrderItemEntity` có thể thiếu tham chiếu sản phẩm, nhưng giữ tên và đơn giá mua. Composition được dùng cho giỏ và dòng giỏ, đơn và dòng đơn, sản phẩm và ảnh. Vòng đời phụ thuộc dựa trên FK xóa dây chuyền trong database. Trong mapping Java, lớp con giữ tham chiếu về cha. Hình không giả định lớp cha có collection hai chiều.

**Giới hạn và vị trí.** Getter, setter và callback lifecycle thường quy được lược bớt. Nghiệp vụ nằm ở service. Nên đặt hình ở mục thiết kế lớp sau ERD.

**Chú thích hình.** Hình 07. Các lớp JPA, thuộc tính chính và bội số nghiệp vụ.

**Căn cứ.** Các file `UserEntity.java`, `RoleEntity.java`, `AddressEntity.java`, `CategoryEntity.java`, `ProductEntity.java`, `ProductImageEntity.java`, `CartEntity.java`, `CartItemEntity.java`, `OrderEntity.java`, `OrderItemEntity.java` và migration V2–V7.

## 08. Sơ đồ cơ chế lưu trữ đệm Redis

**Mục đích và thành phần.** Sơ đồ mô tả cơ chế cache-aside đối với API chi tiết sản phẩm. Thành phần gồm `ProductServiceImpl`, Spring Cache, Redis, PostgreSQL và `CatalogCacheInvalidationListener`. Redis lưu dữ liệu đã map thành `ProductResponse` với key `product-detail::{id}`. TTL mặc định 600 giây, được cấu hình qua biến môi trường.

**Luồng và ý nghĩa.** Cache hit trả DTO đã có. Nếu cache miss hoặc xảy ra lỗi đọc Redis, service đọc sản phẩm và ảnh từ PostgreSQL. Chỉ chi tiết hợp lệ của sản phẩm ACTIVE được cache. Lỗi ghi Redis được ghi warning, request vẫn có thể trả chi tiết từ PostgreSQL. Khi Admin cập nhật sản phẩm, service phát sự kiện invalidation trong transaction. Listener xóa key sau commit. Checkout áp dụng cơ chế tương tự cho các sản phẩm thay đổi số lượng tồn, còn thay đổi danh mục clear cache chi tiết.

**Giới hạn và vị trí.** Phạm vi hiện tại là chi tiết sản phẩm. Các API giỏ, danh sách và bộ lọc làm việc theo đường truy vấn riêng. Nên đặt hình ở mục tối ưu truy cập dữ liệu và xử lý lỗi dịch vụ phụ.

**Chú thích hình.** Hình 08. Đọc cache, fallback và vô hiệu cache sản phẩm sau commit.

**Căn cứ.** `product/service/ProductServiceImpl.java`, `common/cache/RedisCacheConfig.java`, `common/cache/CatalogCacheInvalidationListener.java`, `category/service/CategoryServiceImpl.java`, `order/service/CheckoutServiceImpl.java`, `backend/src/main/resources/application.yml`.

## 09. Sơ đồ xử lý sự kiện đặt hàng bằng Apache Kafka

**Mục đích và thành phần.** Hình theo dõi đường đi của sự kiện đặt hàng từ transaction checkout đến consumer. Sau khi lưu đơn và dòng hàng, service phát `OrderCreatedDomainEvent` trong ứng dụng. `OrderCreatedKafkaListener` chỉ xử lý callback khi transaction đã commit. Listener chạy trên executor và chuyển sự kiện nội bộ thành `OrderCreatedEvent` phiên bản 1.

**Luồng và ý nghĩa.** `KafkaOrderEventProducer` dùng orderId làm key và gửi lên topic `order.created`. Payload gồm eventId, eventType, version, orderId và occurredAt. Consumer kiểm tra bản ghi rồi ghi log mã sự kiện và mã đơn. Nếu Kafka bị tắt qua cấu hình, thành phần Kafka tương ứng không được tạo. Nếu broker lỗi khi gửi ở chế độ bật, producer ghi warning và đơn vẫn tồn tại. Nếu transaction rollback, callback sau commit không chạy.

**Giới hạn và vị trí.** Consumer hiện phục vụ kiểm tra và ghi log. Cơ chế gửi là best effort, chưa có Transactional Outbox, retry bền vững hoặc exactly-once. Đặt hình ở mục thiết kế giao tiếp bất đồng bộ.

**Chú thích hình.** Hình 09. Phát sự kiện sau commit và nhận bản ghi `order.created`.

**Căn cứ.** `order/service/CheckoutServiceImpl.java`, `messaging/event/OrderCreatedDomainEvent.java`, `messaging/event/OrderCreatedEvent.java`, `messaging/listener/OrderCreatedKafkaListener.java`, `messaging/producer/KafkaOrderEventProducer.java`, `messaging/consumer/OrderEventConsumer.java`, `messaging/config/KafkaTopicConfig.java`.

## 10. Sơ đồ tuần tự gửi email xác nhận đơn hàng

**Mục đích và thành phần.** Hình giải thích mối quan hệ giữa việc lưu đơn và gửi thư xác nhận. Các thành phần chính là `CheckoutServiceImpl`, PostgreSQL, `OrderEmailListener`, `EmailServiceImpl`, SMTP client qua Spring Mail và Mailpit cho môi trường thử nghiệm. Sự kiện nội bộ mang dữ liệu đơn cần dùng khi render email.

**Luồng và ý nghĩa.** Checkout phát `OrderConfirmationEvent` sau khi chuẩn bị xong dữ liệu đơn trong transaction. Khi transaction rollback, listener sau commit không được gọi. Sau commit thành công, listener giao tác vụ cho executor. Nếu email bật, service dùng Thymeleaf render template HTML, tạo MIME message và gọi JavaMailSender. Mailpit nghe cổng SMTP local 1025 và cho phép đọc thư qua giao diện cổng 8025. Khi SMTP lỗi hoặc timeout, service ghi warning. Đơn đã commit vẫn có thể truy vấn.

**Giới hạn và vị trí.** Mailpit là nơi tiếp nhận thư thử nghiệm. Gửi thư phụ thuộc vào cấu hình email và cơ chế best effort sau commit. Nên đặt hình ở mục tích hợp hệ thống, ngay sau hình Kafka.

**Chú thích hình.** Hình 10. Gửi email HTML sau khi checkout commit.

**Căn cứ.** `order/service/CheckoutServiceImpl.java`, `email/event/OrderConfirmationEvent.java`, `email/listener/OrderEmailListener.java`, `email/service/EmailServiceImpl.java`, `backend/src/main/resources/templates/email/order-confirmation.html`, `backend/src/main/resources/application.yml`, `infra/docker-compose.yml`.

## 11. Sơ đồ triển khai hệ thống

**Mục đích và thành phần.** Hình thể hiện cách chạy local theo tài liệu demo. Vite và Spring Boot là hai tiến trình trên máy Windows. Trình duyệt truy cập giao diện React qua cổng 5173. Vite proxy đường dẫn `/api` tới backend ở cổng 8080. Docker Desktop chạy Linux Engine và đưa PostgreSQL, Redis, Kafka KRaft, Mailpit vào mạng Compose mặc định của project.

**Giao tiếp và ý nghĩa.** Spring Boot kết nối PostgreSQL bằng JDBC qua cổng 5432, Redis qua 6379 và Kafka qua 9092. Gửi thư thử qua SMTP tại 1025, còn người kiểm thử đọc Mailpit qua 8025. Các cổng dịch vụ được publish trên loopback `127.0.0.1`. Cổng controller Kafka 9093 được dùng trong container, còn địa chỉ broker quảng bá là `localhost:9092`. Compose quản lý volume `postgres_data` để giữ dữ liệu PostgreSQL qua các lần khởi động thông thường.

**Giới hạn và vị trí.** Backend có Dockerfile trong repository, nhưng hình trình bày đường chạy bằng Maven Wrapper và Vite của demo hiện tại. Nên đặt hình ở chương triển khai và kiểm thử.

**Chú thích hình.** Hình 11. Các tiến trình host, container Compose và cổng dịch vụ local.

**Căn cứ.** `infra/docker-compose.yml`, `backend/Dockerfile`, `backend/src/main/resources/application.yml`, `frontend/vite.config.ts`, `frontend/package.json`, `docs/demo-guide.md`.
