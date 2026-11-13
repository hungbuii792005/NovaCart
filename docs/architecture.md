# Kiến trúc Phase 1

Repository là modular monolith gồm backend Spring Boot và frontend React.

- `backend/`: Java 17, Spring Boot 3.5.7, Maven Wrapper, REST API, JPA/Flyway và OpenAPI.
- `frontend/`: React, TypeScript, Vite, Tailwind CSS, Axios, React Router và TanStack Query.
- `infra/`: PostgreSQL 16 chạy bằng Docker Compose.
- `docs/`: tài liệu và tiến độ.

Frontend gọi `/api/v1` qua Vite proxy trong development. Backend cho phép CORS từ `http://localhost:5173`.
