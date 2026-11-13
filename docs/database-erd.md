# ERD và Data Dictionary — Phase 3

## Phạm vi và quyết định

Phase 3 tạo schema persistence core cho modular monolith. Không tạo controller/service nghiệp vụ và không triển khai authentication, CRUD, cart hay checkout.

- `roles` được để dành cho Phase 4 vì thuộc authorization.
- `addresses` chưa tạo: order lưu snapshot giao hàng (`shipping_recipient`, `shipping_phone`, `shipping_address`) để lịch sử đơn không phụ thuộc địa chỉ hiện tại.
- `product_images` được tạo vì thuộc dữ liệu sản phẩm và có quan hệ độc lập.
- `order_items.product_id` nullable với `ON DELETE SET NULL`; order vẫn giữ snapshot `product_name` và `unit_price` khi product bị xóa/ngừng bán.
- Product/category/user không dùng cascade delete để tránh xóa dây chuyền dữ liệu nghiệp vụ.

## ERD

```mermaid
erDiagram
    USERS ||--o| CARTS : owns
    USERS ||--o{ ORDERS : places
    CATEGORIES ||--o{ PRODUCTS : groups
    PRODUCTS ||--o{ PRODUCT_IMAGES : has
    CARTS ||--o{ CART_ITEMS : contains
    PRODUCTS ||--o{ CART_ITEMS : selected
    ORDERS ||--o{ ORDER_ITEMS : contains
    PRODUCTS o|--o{ ORDER_ITEMS : snapshots

    USERS {
        bigint id PK
        varchar email UK
        varchar display_name
        varchar status
        timestamp created_at
        timestamp updated_at
    }
    CATEGORIES {
        bigint id PK
        varchar name
        varchar slug UK
        varchar sku UK
        varchar description
        varchar status
        timestamp created_at
        timestamp updated_at
    }
    PRODUCTS {
        bigint id PK
        bigint category_id FK
        varchar name
        varchar slug UK
        text description
        numeric price
        integer stock
        varchar status
        bigint version
        timestamp created_at
        timestamp updated_at
    }
    PRODUCT_IMAGES {
        bigint id PK
        bigint product_id FK
        varchar image_url
        varchar alt_text
        integer sort_order
    }
    CARTS {
        bigint id PK
        bigint user_id FK_UK
        varchar status
        timestamp created_at
        timestamp updated_at
    }
    CART_ITEMS {
        bigint id PK
        bigint cart_id FK
        bigint product_id FK
        integer quantity
    }
    ORDERS {
        bigint id PK
        bigint user_id FK
        varchar status
        varchar payment_method
        numeric subtotal
        numeric total_amount
        varchar shipping_recipient
        varchar shipping_phone
        text shipping_address
        timestamp created_at
        timestamp updated_at
    }
    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint product_id FK_NULL
        varchar product_name
        numeric unit_price
        integer quantity
        numeric line_total
    }
```

## Data Dictionary

| Table | Column | Type | Constraints / meaning |
|---|---|---|---|
| users | id | BIGINT identity | PK |
| users | email | VARCHAR(320) | NOT NULL, UNIQUE |
| users | display_name | VARCHAR(120) | NOT NULL |
| users | status | VARCHAR(20) | ACTIVE/INACTIVE CHECK |
| categories | id | BIGINT identity | PK |
| categories | name | VARCHAR(120) | NOT NULL |
| categories | slug | VARCHAR(140) | NOT NULL, UNIQUE |
| categories | status | VARCHAR(20) | ACTIVE/INACTIVE CHECK |
| products | id | BIGINT identity | PK |
| products | category_id | BIGINT | FK categories, NOT NULL, indexed |
| products | name | VARCHAR(180) | NOT NULL |
| products | slug | VARCHAR(200) | NOT NULL, UNIQUE |
| products | sku | VARCHAR(80) | NOT NULL, UNIQUE; V4 |
| products | price | NUMERIC(19,2) | NOT NULL, >= 0 |
| products | stock | INTEGER | NOT NULL, >= 0 |
| products | status | VARCHAR(20) | ACTIVE/INACTIVE CHECK |
| products | version | BIGINT | JPA optimistic locking |
| product_images | product_id | BIGINT | FK products, delete with product |
| product_images | image_url | VARCHAR(2048) | NOT NULL, unique per product |
| carts | user_id | BIGINT | FK users, UNIQUE: one cart/user |
| carts | status | VARCHAR(20) | ACTIVE/ORDERED/ABANDONED CHECK |
| cart_items | cart_id/product_id | BIGINT | FKs, composite UNIQUE |
| cart_items | quantity | INTEGER | NOT NULL, > 0 |
| orders | user_id | BIGINT | FK users, indexed with created_at |
| orders | status | VARCHAR(20) | PENDING/CONFIRMED/SHIPPED/COMPLETED/CANCELLED |
| orders | payment_method | VARCHAR(20) | COD/MOCK_OFFLINE |
| orders | subtotal/total_amount | NUMERIC(19,2) | NOT NULL, >= 0 |
| orders | shipping_* | VARCHAR/TEXT | Snapshot, not a mutable address FK |
| order_items | order_id | BIGINT | FK orders, delete with order |
| order_items | product_id | BIGINT nullable | FK products, ON DELETE SET NULL |
| order_items | product_name | VARCHAR(180) | Required purchase snapshot |
| order_items | unit_price/line_total | NUMERIC(19,2) | Required money snapshots, >= 0 |
| order_items | quantity | INTEGER | NOT NULL, > 0 |

## Phase 7 address/idempotency extension

Migration V7 bổ sung:

- `addresses`: thuộc sở hữu `users` qua `user_id`; checkout chỉ nhận address thuộc user hiện tại.
- `orders.checkout_key`: khóa idempotency theo user, unique `(user_id, checkout_key)`.
- Order vẫn snapshot recipient/phone/address để không phụ thuộc thay đổi address sau này.

## Migration policy

- V1 `schema_metadata` đã áp dụng và không sửa.
- V2 `create_ecommerce_core_schema` tạo toàn bộ bảng core, constraints và indexes.
- V4 `add_product_sku` bổ sung SKU bắt buộc/unique cho product.
- V5 `add_category_name_unique_index` bổ sung unique index cho category name trên PostgreSQL.
- V7 `add_addresses_and_checkout_idempotency` bổ sung address ownership và checkout idempotency.
- Các migration sau chỉ được thêm version mới; không sửa migration đã chạy.
- Hibernate dùng `ddl-auto=validate`, nên schema phải được thay đổi bằng Flyway.

## JPA safety

Entity chỉ dùng persistence layer, không trả trực tiếp từ REST API. Các quan hệ `ManyToOne`/`OneToOne` dùng `LAZY`; không cấu hình cascade delete ở các quan hệ user/category/product. Snapshot order item bảo vệ lịch sử đơn; `ProductEntity.version` chuẩn bị cho optimistic locking ở Phase checkout.
