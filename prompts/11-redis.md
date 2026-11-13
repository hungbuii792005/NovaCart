# PROMPT 11 — Redis Cache

Đọc AGENTS.md và API hiện có. Theo tuần 10: thêm Redis bằng Docker Compose và Spring Cache; cache categories, product detail, featured/bestselling products nếu có logic thực; cân nhắc cart cache chỉ khi semantics và consistency rõ. Đặt TTL, naming key, serialization, cache invalidation khi cập nhật/xóa product/category, bảo đảm không cache dữ liệu riêng tư giữa users. Khi Redis down, mô tả behavior/fallback phù hợp. Chứng minh hit/miss và invalidate bằng integration tests hoặc logs đo được; không tự tuyên bố tăng hiệu năng khi chưa đo. Cập nhật docs.
