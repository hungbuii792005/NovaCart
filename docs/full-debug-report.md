# Báo cáo debug sau Phase 13

Ngày kiểm thử 20/11/2026

## Danh sách lỗi ghi nhận trước khi sửa

| ID | Mức độ | Cách tái hiện và kết quả ban đầu | Kết quả mong đợi |
| --- | --- | --- | --- |
| DBG-01 | P0 CRITICAL | Gửi đồng thời hai checkout cùng giỏ với hai key. API trả 201 cho cả hai request và tạo hai ID. Cùng key thì một request nhận 409. | Một đơn cho một giỏ. Checkout lặp cùng key nhận lại cùng đơn. |
| DBG-02 | P0 CRITICAL | Mở địa chỉ của tài khoản A, đăng xuất, đăng nhập B trong cùng tab rồi mở địa chỉ khi GET đang chờ. UI hiển thị địa chỉ A trước khi tải xong. | Dữ liệu chỉ thuộc phiên hiện tại. |
| DBG-03 | P1 HIGH | Bật Mailpit và Kafka, checkout COD. Chromium vẫn ở `/checkout` sau 5 giây trong 1/9 bài E2E. REST checkout lặp mất khoảng 5 giây. | Trả kết quả đơn đã commit kịp thời, sau đó chuyển đến chi tiết. |
| DBG-04 | P1 HIGH | Đăng nhập và bấm **Chi tiết** từ card sản phẩm. Nút **Đăng xuất** biến mất sau điều hướng. | Giữ phiên khi điều hướng bên trong ứng dụng. |
| DBG-05 | P1 HIGH | Hai lần thêm cùng sản phẩm đồng thời với tài khoản mới. Kết quả 201/409 và số lượng 1. | Cả hai lần thêm hợp lệ được lưu, số lượng 2. |
| DBG-06 | P1 HIGH | ADMIN bấm **Sửa** rồi lưu. Form vẫn ghi **Thêm sản phẩm** và gửi POST, HTTP 409. | Gửi PUT tới sản phẩm đang sửa và bảo toàn ảnh. |
| DBG-07 | P2 MEDIUM | Mở chi tiết để nạp cache, checkout một đơn vị. Chi tiết báo còn 8, danh sách báo còn 7. | Tồn kho trên chi tiết khớp với PostgreSQL sau commit. |
| DBG-08 | P2 MEDIUM | Bấm **+** khi giỏ đã bằng tồn kho hoặc xóa danh mục đang có sản phẩm. API trả 422/409, UI không báo lỗi và Chromium ghi nhận Promise rejection. | Thông báo lỗi ngay tại thao tác, dữ liệu giữ nguyên. |
| DBG-09 | P2 MEDIUM | Lưu địa chỉ với số điện thoại `x`. API trả 201. | Trả 400 và hiển thị lỗi định dạng. |
| DBG-10 | P2 MEDIUM | Mở trang địa chỉ/customer và trang quản trị ở viewport 375 px. Chiều rộng tài liệu lần lượt 404 và 500 px. | Nội dung nằm trong viewport, bảng dài cuộn trong vùng bảng. |
| DBG-11 | P1 HIGH | Gửi CORS preflight đến `/api/v1/cart` từ `http://localhost:5173` với header Authorization. Endpoint trả 401; preflight đến health trả 200. | Origin cho phép nhận preflight 200. GET thật vẫn yêu cầu JWT. |
| DBG-12 | P2 MEDIUM | Mở URL có `categoryId` bằng Chromium. API lọc đúng, dropdown hiển thị rỗng sau khi danh mục tải xong. | Dropdown đồng bộ với URL khi mở link trực tiếp hoặc điều hướng Back. |
| DBG-13 | P2 MEDIUM | Nhập giá từ `101.50` và giá đến `150.50`. Native validation báo input sai bước và chặn GET. | Bộ lọc chấp nhận giá có hai chữ số thập phân. |
| DBG-14 | P2 MEDIUM | Sản phẩm `INACTIVE` biến mất khỏi danh sách, URL chi tiết trực tiếp vẫn trả 200. | Chi tiết công khai trả 404, ADMIN vẫn quản lý được sản phẩm. |
| DBG-15 | P3 LOW | Chạy backend trỏ Redis đến cổng đóng rồi checkout hoặc sửa catalog. HTTP thành công nhưng mỗi lần invalidation ghi stack trace `TransactionSynchronization.afterCompletion threw exception`. | Invalidation báo warning có ngữ cảnh và PostgreSQL tiếp tục phục vụ. |
| DBG-16 | P3 LOW | Nhập khoảng giá đảo ngược. Chromium gửi bốn GET cùng trả 422 trước khi hiện thông báo sau khoảng 7 giây. | Hiển thị lỗi sau phản hồi 422 đầu tiên. |

## Môi trường và kiểm thử ban đầu

- Windows PowerShell, Java 17.0.11, Spring Boot 3.5.7, Maven Wrapper 3.10.0, Node 24.14.1, npm 11.11.0, Vite 8.3.8 và Chromium.
- Compose PostgreSQL 16, Redis 7.4, Kafka KRaft 3.9.1 và Mailpit v1.27 đang healthy. Audit dùng database PostgreSQL riêng cho browser và Maven. API health trực tiếp và qua Vite trả 200.
- Baseline build và lint chạy thành công. Baseline Playwright có 8 bài pass và 1 bài fail trên checkout COD. Trace lưu trong `frontend/test-results/full-debug-baseline`.
- Các ảnh tái hiện và kết quả trình duyệt lưu trong `frontend/test-results/full-debug-evidence` và được Git ignore.

## Nguyên nhân, file sửa và kiểm tra lại

| ID | Nguyên nhân gốc và bản sửa | File chính | Kiểm tra lại |
| --- | --- | --- | --- |
| DBG-01 | Hai transaction đọc cùng giỏ trước khi xóa. Khóa dòng khách hàng trước khi đọc giỏ và kiểm tra key. Checkout cập nhật tồn kho theo thứ tự ID sản phẩm. UI giữ key khi thử lại và chặn submit đồng thời. | `CheckoutServiceImpl.java`, `CartItemRepository.java`, `UserRepository.java`, `CommercePages.tsx` | Cùng key trả cùng ID, khác key nhận 201/422. Chromium bấm đúp tạo một đơn. Tổng tiền, chi tiết đơn, tồn kho và giỏ khớp. |
| DBG-02 | Query key riêng tư dùng chung giữa các phiên. Dùng ID khách hàng trong key, xóa cache riêng tư khi kết thúc hoặc đổi phiên, xử lý hết hạn theo thời lượng JWT và token của request. | `AuthContext.tsx`, `client.ts`, `AddressPage.tsx`, `CommercePages.tsx` | Playwright giữ GET của tài khoản B đang chờ và kiểm tra UI. B chỉ thấy loading rồi danh sách trống. JWT đã hết hạn bị API thật từ chối với 401. |
| DBG-03 | Listener SMTP và khởi tạo send Kafka có thể chặn HTTP dù database đã commit. Chạy listener bất đồng bộ sau commit trên executor giới hạn, cấu hình timeout mạng. | `BackendApplication.java`, `OrderEmailListener.java`, `OrderCreatedKafkaListener.java`, `application.yml` | Checkout COD chuyển tới chi tiết trong Chromium. Khi trỏ SMTP và Kafka tới cổng đóng, checkout vẫn trả 201 và đọc lại được đơn. |
| DBG-04 | Card dùng liên kết tải lại tài liệu, làm mất JWT trong memory. Chuyển sang React Router `Link`. | `Ui.tsx`, `CatalogPages.tsx` | Playwright bấm **Chi tiết**, thấy đúng sản phẩm và nút **Đăng xuất** còn hiện. |
| DBG-05 | Tìm và tạo cart có thể chạy đồng thời trước khi row đầu tiên tồn tại. Mọi thao tác cart và checkout dùng cùng khóa theo khách hàng. | `CartServiceImpl.java`, `UserRepository.java` | Hai POST hợp lệ đều trả 201, cart có một dòng với số lượng 2. |
| DBG-06 | Nút **Sửa** chỉ nạp form và chưa gán ID. Payload Admin cũng luôn gửi mảng ảnh rỗng. Lưu ID khi sửa và để backend giữ ảnh khi không có trường ảnh. Database có sẵn có 6/6 URL ảnh tương đối, được giữ nguyên theo cách này. | `AdminPages.tsx`, `ProductServiceImpl.java` | Chromium gửi PUT 200 khi đổi giá thành 124,50. Danh sách ảnh trả về giữ nguyên ID, URL và metadata. |
| DBG-07 | Checkout cập nhật tồn kho trực tiếp mà chưa phát invalidation. Evict chi tiết từng sản phẩm thay đổi sau commit. | `CheckoutServiceImpl.java` | Tồn kho cache từ 8 xuống 6 sau khi mua 2. Checkout thiếu hàng giữ tồn kho và giỏ, không tạo đơn. |
| DBG-08 | Handler chờ mutation trực tiếp và không xử lý lỗi tại UI. Dùng mutation/error state ở giỏ, địa chỉ và quản trị. | `CommercePages.tsx`, `AddressPage.tsx`, `AdminPages.tsx`, `client.ts` | Lỗi 422 khi tăng vượt tồn và 409 khi xóa danh mục có sản phẩm hiện inline. Chromium hết Promise rejection trong luồng kiểm tra. |
| DBG-09 | DTO chỉ kiểm tra rỗng và độ dài, cho phép giá trị không có chữ số. Bổ sung Jakarta Validation và hiển thị thông báo trường. | `AddressRequest.java`, `messages*.properties`, `AddressPage.tsx` | `x` trả 400 và hiện thông báo. Số có mã quốc gia, khoảng trắng và 9 chữ số sau mã được chấp nhận. |
| DBG-10 | Điều hướng ép nhiều link vào một hàng, các ô form Admin có chiều rộng tối thiểu lớn. Cho menu xuống hàng và giới hạn chiều rộng ô. | `Layout.tsx`, `AdminPages.tsx` | Đo `scrollWidth` bằng 375 ở viewport 375×812 trên customer và admin. |
| DBG-11 | Spring Security xử lý request trước cấu hình CORS của MVC. Cho filter chain dùng cấu hình CORS hiện có. | `SecurityConfig.java`, `AuthenticationIntegrationTest.java` | Origin hợp lệ preflight 200. Origin ngoài allowlist 403. GET thật không token vẫn 401. |
| DBG-12 | Dropdown uncontrolled khởi tạo khi danh mục chưa có. Giữ categoryId có kiểm soát theo filter URL. | `CatalogPages.tsx` | URL deep link chọn đúng danh mục sau khi API tải xong. |
| DBG-13 | Input number mặc định chỉ cho bước số nguyên. Đặt bước `0.01`. | `CatalogPages.tsx` | Chromium áp dụng khoảng giá có phần thập phân, hiển thị đúng sản phẩm và empty state. |
| DBG-14 | Public detail tra cứu theo ID mà không xét trạng thái. Yêu cầu `ACTIVE` trong public detail. | `ProductServiceImpl.java` | Public GET trả 404 sau khi chuyển INACTIVE, Admin list vẫn tìm được sản phẩm. |
| DBG-15 | Listener gọi trực tiếp Redis cache và bỏ qua handler lỗi của Spring Cache. Chuyển lỗi clear/evict sang handler có ngữ cảnh. | `CatalogCacheInvalidationListener.java` | Khi trỏ Redis tới cổng đóng, catalog và checkout thành công qua PostgreSQL. Log chỉ có warning Redis tương ứng, hết lỗi `afterCompletion`. |
| DBG-16 | TanStack Query retry mặc định cả lỗi xác định từ client. Dừng retry với HTTP 4xx. | `main.tsx`, `regression.spec.ts` | Chromium gửi một GET 422 và thấy thông báo trong giới hạn 3 giây. |

## Các trang và thao tác qua Chromium

| Trang | Thao tác thực tế |
| --- | --- |
| Trang chủ, đăng ký, đăng nhập, hồ sơ | Đăng ký với validation, đăng nhập đúng/sai, mở hồ sơ, đăng xuất, kiểm tra protected route và đổi tài khoản trong cùng tab. |
| Catalog và chi tiết sản phẩm | Tìm theo tên, đổi danh mục, sắp xếp, phân trang, nhập khoảng giá có phần thập phân, mở chi tiết bằng link, thử ảnh nhập sai và kiểm tra ảnh dự phòng. |
| Giỏ, địa chỉ, checkout COD | Thêm lại cùng sản phẩm, tăng/giảm, xóa, vượt tồn kho, nhập địa chỉ sai/hợp lệ, sửa/xóa địa chỉ, chọn địa chỉ rồi đặt hàng. |
| Lịch sử và chi tiết đơn | Xác minh đơn vừa tạo, snapshot tên/số lượng/giá và tổng tiền, mở lại từ lịch sử, kiểm tra truy cập của tài khoản khác qua API. |
| Admin Dashboard, Products, Categories, Orders, Order detail và Users | Kiểm tra thống kê, CRUD sản phẩm/danh mục, xác nhận modal xóa, chuyển trạng thái đơn sang CONFIRMED, kiểm tra role CUSTOMER bị chặn. |

Viewport desktop 1440×900 và mobile 375×812. Ảnh minh chứng [catalog](../frontend/test-results/full-debug-evidence/after-catalog-desktop.png), [checkout](../frontend/test-results/full-debug-evidence/after-checkout-desktop.png), [chi tiết đơn](../frontend/test-results/full-debug-evidence/after-order-detail-desktop.png), [Admin Dashboard](../frontend/test-results/full-debug-evidence/after-admin-dashboard.png), [customer mobile](../frontend/test-results/full-debug-evidence/after-customer-mobile.png), [admin mobile](../frontend/test-results/full-debug-evidence/after-admin-mobile.png).

Lượt kiểm tra cuối ghi nhận 0 lỗi JavaScript. Các báo lỗi resource trong console tương ứng với trường hợp cố ý thử, gồm ảnh 404, khoảng giá sai 422, xóa danh mục đang được dùng 409 và API yêu cầu đăng nhập 401. Trong suite có thêm trường hợp validation 400 và phân quyền 403. Lỗi HTTP 5xx bất ngờ không xuất hiện trong các luồng đã chạy.

## Kết quả kiểm thử cuối

| Kiểm thử | Trạng thái | Bằng chứng |
| --- | --- | --- |
| Backend Tests | PASS | `.\mvnw.cmd clean test` exit 0. 64 bài, 0 lỗi, 0 bỏ qua. |
| Frontend Build | PASS | `npm run build` exit 0, gồm TypeScript và Vite. |
| Frontend Lint | PASS | `npm run lint` exit 0, còn một warning Fast Refresh ở `AuthContext.tsx`. |
| Playwright E2E | PASS | 13/13 Chromium trên Vite và backend thật. Thực hiện thêm lượt duyệt desktop/mobile và lượt xác minh hết hạn JWT 15 giây qua backend QA. |
| PostgreSQL Integration | PASS | PostgreSQL 16.16, Flyway xác thực 7 migration. Checkout tạo đúng một đơn với item, tổng tiền và tồn kho đúng. Khi thiếu tồn ở sản phẩm thứ hai, request trả 422, tồn và giỏ giữ nguyên, lịch sử chưa có đơn. |
| Email Integration | PASS | Mailpit nhận HTML có ID đơn, sản phẩm, tổng tiền và địa chỉ. Sau một rollback và một checkout thành công, inbox của khách QA có đúng một thư. Khi SMTP không kết nối, đơn vẫn đọc lại được. |
| Redis Integration | PASS | Cache hit, TTL, invalidation khi cập nhật catalog và checkout. Instance QA trỏ Redis tới cổng đóng vẫn đọc tồn kho thật, checkout 201 và warning theo ngữ cảnh. |
| Kafka Integration | PASS | Broker/topic `order.created`, producer/consumer thật, payload có orderId. Kiểm tra transaction boundary thành công. Backend chạy khi Kafka disabled và trả 201 cho checkout khi broker cấu hình không kết nối. |

## Giới hạn và kết luận

- Tổng cộng 16 lỗi đã tái hiện và sửa trong phạm vi audit, gồm P0 2, P1 5, P2 7 và P3 2.
- Demo dùng JWT memory-only và thanh toán COD. Reload yêu cầu đăng nhập lại.
- Backend QA khi bật Kafka nhưng broker không truy cập được mất khoảng 55 giây để khởi động, sau đó API và checkout hoạt động. Email và Kafka gửi theo cơ chế best effort sau commit.
- Đã kiểm tra viewport trên Chromium. Safari, Firefox, thiết bị vật lý và tải production ở trạng thái NOT RUN.
- Database QA tách khỏi database demo có sẵn. Ảnh, video và log kiểm thử được lưu cục bộ.
- **READY FOR DEMO** cho luồng đã kiểm tra, gồm mua hàng COD và Admin Dashboard.

## Cách chạy lại

1. Chạy `docker compose -f infra/docker-compose.yml up -d --wait` từ root.
2. Khởi động backend với `DB_URL` trỏ đến PostgreSQL QA, JWT secret và ADMIN test truyền qua biến môi trường. Bật `EMAIL_ENABLED=true` và `KAFKA_ENABLED=true` để kiểm tra dịch vụ. Có thể dùng `SPRING_DATA_REDIS_DATABASE` để tách key QA.
3. Chạy `npm run dev` trong `frontend`. Chạy `npm run build`, `npm run lint` và `npx playwright test` khi đã đặt `E2E_ADMIN_EMAIL`, `E2E_ADMIN_PASSWORD` và có sản phẩm demo đang bán/có hàng/hết hàng. Regression mới tạo fixture qua REST.
4. Chạy `.\mvnw.cmd clean test` trong `backend` với database QA riêng và `RUN_SMTP_INTEGRATION=true`, `RUN_REDIS_INTEGRATION=true`, `RUN_KAFKA_INTEGRATION=true`. Đợt audit dùng `MAVEN_ARGS=-o` với cache Maven sẵn có.
