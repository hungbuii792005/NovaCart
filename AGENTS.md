# PROJECT INSTRUCTIONS — ECOMMERCE FULLSTACK

## Source of truth and constraints
This is a graduation internship e-commerce project. Preserve requirements from the supplied internship outline (13-week plan). The user-selected stack is React + TypeScript + Vite + Tailwind, Java 17 + Spring Boot 3 (NOT Spring Boot 4), PostgreSQL, Spring Data JPA/Hibernate, Jakarta Validation, Lombok, REST/OpenAPI, Redis, Kafka, Spring Mail + Thymeleaf, Maven profiles, Docker. Spring Security/JWT and Flyway are implementation proposals, not explicitly prescribed by the outline. Do not quietly replace specified technologies. If requirements conflict, report the conflict before changing code.

## Repository architecture
Root folders: backend/, frontend/, infra/, docs/. One repository, modular monolith. Java package com.ecommerce with common/, auth/, user/, category/, product/, cart/, order/, email/, messaging/. Within each feature use controller/, dto/, entity/, repository/, service/ as needed. React is feature-oriented. No microservices.

## Engineering rules
1. Inspect actual workspace files and dependency versions before modifying anything; reuse existing code.
2. Plan the small requested phase; do not implement future phases without instruction.
3. Keep REST controllers thin; business logic in services; repositories for persistence; never expose JPA entities as public response DTOs.
4. Validate requests with Jakarta Validation and report via consistent API responses; centralized exception handler; custom enum validator at the required phase.
5. Database schema changes via Flyway migrations; do not rely on ddl-auto=update in normal development. Use decimal/BigDecimal for money, transaction boundaries for checkout, and concurrency-safe stock handling.
6. Auth: use Spring Security, hashed passwords, least privilege; protect admin endpoints. Never put credentials, JWT secrets, API keys or .env files in git. Prefer secure token storage and explain the choice. Never fake successful login/payment/email.
7. Use real REST connectivity rather than mock successes when verification is requested. All external services should be configurable via environment variables.
8. Tests: backend unit/integration tests and frontend typecheck/build for changed features. Do not claim a command passed unless you executed it and saw exit status/output.
9. Do not auto-install global software or delete/rewrite unrelated files. Before destructive commands, migration resets or overwriting user work, ask.
10. Keep docs/architecture.md, docs/api-contract.md, docs/progress.md, README.md updated per phase. Provide endpoints, sample payloads, commands, files changed, tests, limitations, and next step.
11. Commit at milestone boundaries only if requested; propose commit messages otherwise.
12. Responses to user in Vietnamese. Code identifiers in English. Comment only for non-obvious intent.

## Definition of Done
Feature runs on local environment, API shape and validation documented, error states handled, security/authorization considered, meaningful tests executed where possible, and no outstanding build errors. If tools/containers unavailable, say unverified and provide reproducible verification steps.

## Workflow for every agent task
A. Inspect workspace and confirm scope. B. Propose short checklist. C. Implement ONLY scope. D. Run relevant build/test commands if available. E. Review diff for secrets/unintended edits. F. Summarize changed files, commands/results, remaining risks, and next prompt.
