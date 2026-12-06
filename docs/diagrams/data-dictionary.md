# Từ điển dữ liệu PostgreSQL

Các bảng dưới đây lấy từ schema `public` của database local `ecommerce` và đã được đối chiếu bằng truy vấn metadata chỉ đọc với Flyway V1–V7. Ký hiệu **PK** chỉ khóa chính, **FK** chỉ khóa ngoại, **UQ** chỉ ràng buộc duy nhất. Cột ghi “Cho phép NULL” phản ánh schema hiện hành. Các điều kiện kiểm tra theo bảng nằm dưới mỗi danh sách cột.

- Bảng nghiệp vụ trong ERD: **11**. Số cột nghiệp vụ được mô tả: **72**.
- `schema_metadata` là bảng metadata kỹ thuật do V1 tạo. `flyway_schema_history` theo dõi các migration. Hai bảng này có trong PostgreSQL và không tham gia quan hệ nghiệp vụ.
- `TIMESTAMP` trong hình ERD là cách viết ngắn của `TIMESTAMP WITHOUT TIME ZONE`.

## `users`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `email` | `VARCHAR(320)` | UQ · NOT NULL | Email dùng để đăng nhập và tra cứu tài khoản. |
| `display_name` | `VARCHAR(120)` | NOT NULL | Tên hiển thị của người dùng. |
| `status` | `VARCHAR(20)` | NOT NULL · DEFAULT `'ACTIVE'` | Trạng thái tài khoản. |
| `created_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm tạo bản ghi. |
| `updated_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm cập nhật gần nhất. |
| `password_hash` | `VARCHAR(100)` | Cho phép NULL | Mật khẩu đã băm, có thể NULL ở dữ liệu cũ. |

Ràng buộc PostgreSQL theo bảng

- `ck_users_status` — `CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying])::text[])))`.
- `uk_users_email` — `UNIQUE (email)`.
- `users_pkey` — `PRIMARY KEY (id)`.

## `roles`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `name` | `VARCHAR(30)` | UQ · NOT NULL | Tên vai trò CUSTOMER hoặc ADMIN. |

Ràng buộc PostgreSQL theo bảng

- `ck_roles_name` — `CHECK (((name)::text = ANY ((ARRAY['CUSTOMER'::character varying, 'ADMIN'::character varying])::text[])))`.
- `roles_pkey` — `PRIMARY KEY (id)`.
- `uk_roles_name` — `UNIQUE (name)`.

## `user_roles`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `user_id` | `BIGINT` | FK → users(id) · PK · NOT NULL | Người dùng được gán quyền. |
| `role_id` | `BIGINT` | FK → roles(id) · PK · NOT NULL | Vai trò được gán cho người dùng. |

Ràng buộc PostgreSQL theo bảng

- `fk_user_roles_role` — `FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE RESTRICT`.
- `fk_user_roles_user` — `FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE`.
- `user_roles_pkey` — `PRIMARY KEY (user_id, role_id)`.

## `addresses`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `user_id` | `BIGINT` | FK → users(id) · NOT NULL | Người dùng tương ứng. |
| `label` | `VARCHAR(80)` | Cho phép NULL | Tên gợi nhớ do khách đặt, ví dụ Nhà. |
| `recipient` | `VARCHAR(120)` | NOT NULL | Họ tên người nhận. |
| `phone` | `VARCHAR(30)` | NOT NULL | Số điện thoại liên hệ. |
| `address_line` | `TEXT` | NOT NULL | Địa chỉ giao hàng chi tiết. |
| `is_default` | `BOOLEAN` | NOT NULL · DEFAULT `false` | Cờ địa chỉ mặc định của khách. |
| `created_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm tạo bản ghi. |
| `updated_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm cập nhật gần nhất. |

Ràng buộc PostgreSQL theo bảng

- `addresses_pkey` — `PRIMARY KEY (id)`.
- `fk_addresses_user` — `FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE`.

## `categories`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `name` | `VARCHAR(120)` | UQ LOWER(name) · NOT NULL | Tên danh mục, duy nhất theo LOWER(name). |
| `slug` | `VARCHAR(140)` | UQ · NOT NULL | Định danh danh mục dùng cho URL và bộ lọc. |
| `description` | `VARCHAR(500)` | Cho phép NULL | Mô tả danh mục. |
| `status` | `VARCHAR(20)` | NOT NULL · DEFAULT `'ACTIVE'` | Trạng thái danh mục. |
| `created_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm tạo bản ghi. |
| `updated_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm cập nhật gần nhất. |

Ràng buộc PostgreSQL theo bảng

- `categories_pkey` — `PRIMARY KEY (id)`.
- `ck_categories_status` — `CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying])::text[])))`.
- `uk_categories_slug` — `UNIQUE (slug)`.

V5 tạo unique index `uk_categories_name_lower` trên `LOWER(name)`.

## `products`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `category_id` | `BIGINT` | FK → categories(id) · NOT NULL | Danh mục chứa sản phẩm. |
| `name` | `VARCHAR(180)` | NOT NULL | Tên sản phẩm. |
| `slug` | `VARCHAR(200)` | UQ · NOT NULL | Định danh sản phẩm dùng cho URL. |
| `description` | `TEXT` | Cho phép NULL | Thông tin mô tả sản phẩm. |
| `price` | `NUMERIC(19,2)` | NOT NULL | Đơn giá hiện tại. |
| `stock` | `INTEGER` | NOT NULL · DEFAULT `0` | Lượng tồn hiện tại. |
| `status` | `VARCHAR(20)` | NOT NULL · DEFAULT `'ACTIVE'` | Trạng thái bán của sản phẩm. |
| `version` | `BIGINT` | NOT NULL · DEFAULT `0` | Số phiên bản dùng cho optimistic locking. |
| `created_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm tạo bản ghi. |
| `updated_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm cập nhật gần nhất. |
| `sku` | `VARCHAR(80)` | UQ · NOT NULL | Mã tồn kho duy nhất. |

Ràng buộc PostgreSQL theo bảng

- `ck_products_price_non_negative` — `CHECK ((price >= (0)::numeric))`.
- `ck_products_status` — `CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying])::text[])))`.
- `ck_products_stock_non_negative` — `CHECK ((stock >= 0))`.
- `fk_products_category` — `FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT`.
- `products_pkey` — `PRIMARY KEY (id)`.
- `uk_products_sku` — `UNIQUE (sku)`.
- `uk_products_slug` — `UNIQUE (slug)`.

## `product_images`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `product_id` | `BIGINT` | FK → products(id) · UQ ghép · NOT NULL | Sản phẩm tham chiếu. |
| `image_url` | `VARCHAR(2048)` | UQ ghép · NOT NULL | URL hoặc đường dẫn tài nguyên ảnh. |
| `alt_text` | `VARCHAR(255)` | Cho phép NULL | Mô tả ảnh cho giao diện và khả năng tiếp cận. |
| `sort_order` | `INTEGER` | NOT NULL · DEFAULT `0` | Thứ tự hiển thị ảnh. |

Ràng buộc PostgreSQL theo bảng

- `ck_product_images_sort_order` — `CHECK ((sort_order >= 0))`.
- `fk_product_images_product` — `FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE`.
- `product_images_pkey` — `PRIMARY KEY (id)`.
- `uk_product_images_product_url` — `UNIQUE (product_id, image_url)`.

## `carts`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `user_id` | `BIGINT` | FK → users(id) · UQ · NOT NULL | Chủ giỏ, duy nhất để mỗi tài khoản có tối đa một giỏ. |
| `status` | `VARCHAR(20)` | NOT NULL · DEFAULT `'ACTIVE'` | Trạng thái giỏ theo schema. |
| `created_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm tạo bản ghi. |
| `updated_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm cập nhật gần nhất. |

Ràng buộc PostgreSQL theo bảng

- `carts_pkey` — `PRIMARY KEY (id)`.
- `ck_carts_status` — `CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'ORDERED'::character varying, 'ABANDONED'::character varying])::text[])))`.
- `fk_carts_user` — `FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT`.
- `uk_carts_user` — `UNIQUE (user_id)`.

## `cart_items`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `cart_id` | `BIGINT` | FK → carts(id) · UQ ghép · NOT NULL | Giỏ chứa dòng sản phẩm. |
| `product_id` | `BIGINT` | FK → products(id) · UQ ghép · NOT NULL | Sản phẩm tham chiếu. |
| `quantity` | `INTEGER` | NOT NULL | Số lượng đã chọn trong giỏ. |

Ràng buộc PostgreSQL theo bảng

- `cart_items_pkey` — `PRIMARY KEY (id)`.
- `ck_cart_items_quantity_positive` — `CHECK ((quantity > 0))`.
- `fk_cart_items_cart` — `FOREIGN KEY (cart_id) REFERENCES carts(id) ON DELETE CASCADE`.
- `fk_cart_items_product` — `FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT`.
- `uk_cart_items_cart_product` — `UNIQUE (cart_id, product_id)`.

## `orders`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `user_id` | `BIGINT` | FK → users(id) · UQ ghép · NOT NULL | Khách sở hữu đơn. |
| `status` | `VARCHAR(20)` | NOT NULL · DEFAULT `'PENDING'` | Trạng thái xử lý hoặc giao hàng. |
| `payment_method` | `VARCHAR(20)` | NOT NULL · DEFAULT `'COD'` | COD hoặc MOCK_OFFLINE. |
| `subtotal` | `NUMERIC(19,2)` | NOT NULL | Tổng tiền hàng do backend tính. |
| `total_amount` | `NUMERIC(19,2)` | NOT NULL | Tổng giá trị đơn. |
| `shipping_recipient` | `VARCHAR(120)` | Cho phép NULL | Tên người nhận được sao chép lúc đặt hàng. |
| `shipping_phone` | `VARCHAR(30)` | Cho phép NULL | Số điện thoại người nhận lúc đặt hàng. |
| `shipping_address` | `TEXT` | Cho phép NULL | Địa chỉ giao hàng được sao chép lúc đặt hàng. |
| `created_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm tạo bản ghi. |
| `updated_at` | `TIMESTAMP WITHOUT TIME ZONE` | NOT NULL · DEFAULT `CURRENT_TIMESTAMP` | Thời điểm cập nhật gần nhất. |
| `checkout_key` | `VARCHAR(100)` | UQ ghép · Cho phép NULL | Khóa idempotency theo khách; có thể NULL ở đơn cũ. |

Ràng buộc PostgreSQL theo bảng

- `ck_orders_payment_method` — `CHECK (((payment_method)::text = ANY ((ARRAY['COD'::character varying, 'MOCK_OFFLINE'::character varying])::text[])))`.
- `ck_orders_status` — `CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'CONFIRMED'::character varying, 'SHIPPED'::character varying, 'COMPLETED'::character varying, 'CANCELLED'::character varying])::text[])))`.
- `ck_orders_subtotal_non_negative` — `CHECK ((subtotal >= (0)::numeric))`.
- `ck_orders_total_non_negative` — `CHECK ((total_amount >= (0)::numeric))`.
- `fk_orders_user` — `FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT`.
- `orders_pkey` — `PRIMARY KEY (id)`.
- `uk_orders_user_checkout_key` — `UNIQUE (user_id, checkout_key)`.

## `order_items`

| Cột | Kiểu PostgreSQL | Ràng buộc và mặc định | Ý nghĩa nghiệp vụ |
|---|---|---|---|
| `id` | `BIGINT` | PK · NOT NULL · IDENTITY (BY DEFAULT) | Định danh bản ghi. |
| `order_id` | `BIGINT` | FK → orders(id) · NOT NULL | Đơn chứa dòng hàng. |
| `product_id` | `BIGINT` | FK → products(id) · Cho phép NULL | Tham chiếu catalog, có thể NULL sau khi xóa sản phẩm. |
| `product_name` | `VARCHAR(180)` | NOT NULL | Tên sản phẩm được lưu tại thời điểm đặt. |
| `unit_price` | `NUMERIC(19,2)` | NOT NULL | Giá đơn vị được lưu tại thời điểm đặt. |
| `quantity` | `INTEGER` | NOT NULL | Số lượng mua. |
| `line_total` | `NUMERIC(19,2)` | NOT NULL | Tổng giá trị dòng hàng. |

Ràng buộc PostgreSQL theo bảng

- `ck_order_items_line_total_non_negative` — `CHECK ((line_total >= (0)::numeric))`.
- `ck_order_items_quantity_positive` — `CHECK ((quantity > 0))`.
- `ck_order_items_unit_price_non_negative` — `CHECK ((unit_price >= (0)::numeric))`.
- `fk_order_items_order` — `FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE`.
- `fk_order_items_product` — `FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE SET NULL`.
- `order_items_pkey` — `PRIMARY KEY (id)`.

## Chỉ mục phục vụ truy vấn

- V6 bổ sung `pg_trgm`, index GIN `idx_products_name_trgm` và `idx_products_sku_trgm` trên giá trị chữ thường, cùng index ghép `idx_products_category_status_price`.
- Tìm lịch sử theo khách và thời điểm tạo sử dụng index ghép `idx_orders_user_created_at`. Migration cũng khai báo các index hỗ trợ lọc theo trạng thái và các khóa ngoại thường dùng.
- Nguồn schema gồm [Flyway V1–V7](../../backend/src/main/resources/db/migration) và các entity trong [backend/src/main/java/com/ecommerce](../../backend/src/main/java/com/ecommerce).
