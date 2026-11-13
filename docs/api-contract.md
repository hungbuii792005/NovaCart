# API contract Phase 1

## GET `/api/v1/health`

Response `200 OK`:

```json
{
  "success": true,
  "message": "Service is healthy",
  "data": "UP",
  "timestamp": "2026-01-01T00:00:00Z"
}
```

Swagger UI: `http://localhost:8080/swagger-ui.html`.
