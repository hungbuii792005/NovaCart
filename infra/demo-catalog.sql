BEGIN;

INSERT INTO categories (name, slug, description, status)
VALUES
    ('Electronics', 'demo-electronics', 'Technology products', 'ACTIVE'),
    ('Books', 'demo-books', 'Professional and personal development books', 'ACTIVE'),
    ('Lifestyle', 'demo-lifestyle', 'Useful everyday products', 'ACTIVE')
ON CONFLICT DO NOTHING;

WITH demo (category_slug, slug, sku, name, description, price, stock, image_url, image_alt) AS (
    VALUES
        ('demo-electronics', 'nova-click-wireless-mouse', 'NOVA-CLICK', 'NovaClick Wireless Mouse', 'Chuột không dây dáng công thái học với con lăn nhám.', 349000.00, 32, '/products/catalog/wireless-mouse.webp', 'Chuột không dây NovaClick màu graphite'),
        ('demo-electronics', 'nova-link-usb-c-hub', 'NOVA-LINK', 'NovaLink USB-C Hub', 'Hub gọn nhẹ có các cổng USB và HDMI cho bàn làm việc.', 579000.00, 24, '/products/catalog/usb-c-hub.webp', 'Hub USB-C NovaLink màu bạc'),
        ('demo-electronics', 'nova-keys-tkl', 'NOVA-KEYS-TKL', 'NovaKeys TKL Keyboard', 'Bàn phím cơ không có cụm phím số, dễ bố trí trên bàn nhỏ.', 1190000.00, 14, '/products/catalog/mechanical-keyboard.webp', 'Bàn phím cơ NovaKeys TKL'),
        ('demo-electronics', 'nova-sound-go', 'NOVA-SOUND-GO', 'NovaSound Go Headphones', 'Tai nghe không dây dạng chụp tai, đệm vải mềm.', 790000.00, 0, '/products/catalog/wireless-headphones.webp', 'Tai nghe NovaSound Go màu than'),
        ('demo-books', 'nova-book-web-practice', 'NOVA-BOOK-WEB', 'Xây dựng ứng dụng web thực hành', 'Bài tập về REST, biểu mẫu và quản lý dữ liệu trong ứng dụng web.', 189000.00, 28, '/products/book.svg', 'Minh họa sách về ứng dụng web'),
        ('demo-books', 'nova-book-database-notes', 'NOVA-BOOK-DATA', 'Sổ tay thiết kế cơ sở dữ liệu', 'Ví dụ về mô hình quan hệ, chỉ mục và truy vấn cơ bản.', 215000.00, 19, '/products/book.svg', 'Minh họa sách về thiết kế cơ sở dữ liệu'),
        ('demo-books', 'nova-book-testing', 'NOVA-BOOK-QA', 'Kiểm thử phần mềm qua ví dụ', 'Tài liệu thực hành kiểm thử đơn vị, tích hợp và trình duyệt.', 198000.00, 16, '/products/book.svg', 'Minh họa sách về kiểm thử phần mềm'),
        ('demo-lifestyle', 'nova-desk-felt-mat', 'NOVA-DESK-MAT', 'NovaDesk Felt Mat', 'Tấm lót bàn bằng nỉ xám, các góc bo tròn.', 259000.00, 20, '/products/catalog/desk-mat.webp', 'Tấm lót bàn nỉ NovaDesk màu xám'),
        ('demo-lifestyle', 'nova-sip-ceramic-mug', 'NOVA-SIP-MUG', 'NovaSip Ceramic Mug', 'Cốc gốm men xanh nhạt có quai tròn.', 149000.00, 33, '/products/catalog/ceramic-mug.webp', 'Cốc gốm NovaSip màu xanh nhạt'),
        ('demo-lifestyle', 'nova-bottle-mini', 'NOVA-BOTTLE-MINI', 'NovaBottle Mini 350 ml', 'Bình giữ nhiệt nhỏ gọn để mang theo hằng ngày.', 219000.00, 26, '/products/bottle.svg', 'Minh họa bình giữ nhiệt NovaBottle Mini')
), inserted AS (
    INSERT INTO products (category_id, slug, sku, name, description, price, stock, status)
    SELECT c.id, d.slug, d.sku, d.name, d.description, d.price, d.stock, 'ACTIVE'
    FROM demo d JOIN categories c ON c.slug = d.category_slug AND c.status = 'ACTIVE'
    ON CONFLICT DO NOTHING
    RETURNING id, slug
)
INSERT INTO product_images (product_id, image_url, alt_text, sort_order)
SELECT p.id, d.image_url, d.image_alt, 0
FROM inserted p JOIN demo d ON d.slug = p.slug;

WITH replacement (slug, old_url, new_url, alt_text) AS (
    VALUES
        ('nova-keys-mechanical-keyboard', '/products/keyboard.svg', '/products/catalog/mechanical-keyboard.webp', 'Bàn phím cơ NovaKeys'),
        ('nova-sound-wireless-headphones', '/products/audio.svg', '/products/catalog/wireless-headphones.webp', 'Tai nghe không dây NovaSound'),
        ('nova-light-desk-lamp', '/products/keyboard.svg', '/products/catalog/desk-lamp.webp', 'Đèn bàn LED NovaLight')
)
UPDATE product_images image
SET image_url = replacement.new_url, alt_text = replacement.alt_text
FROM replacement JOIN products product ON product.slug = replacement.slug
WHERE image.product_id = product.id AND image.image_url = replacement.old_url AND image.sort_order = 0
  AND NOT EXISTS (
      SELECT 1 FROM product_images existing
      WHERE existing.product_id = product.id AND existing.image_url = replacement.new_url
  );

COMMIT;
