# PROMPT 06 — Tìm kiếm/lọc động bằng Specification

Đọc AGENTS.md và Product API. Xây dựng GET /api/v1/products với keyword, categoryId, minPrice, maxPrice, status, page, size, sort. BẮT BUỘC Spring Data JPA Specification/Criteria API (đáp ứng đề cương tuần 8), không ghép SQL string trực tiếp; validate range min<=max, page size giới hạn, sort whitelist, mặc định chỉ hiển thị sản phẩm ACTIVE. Test từng bộ lọc và tổ hợp nhiều bộ lọc, empty results, sorting. Cập nhật Swagger và api-contract. Chưa làm checkout.
