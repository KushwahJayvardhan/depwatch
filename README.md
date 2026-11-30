# DepWatch – Dependency Freshness Dashboard

Upload a `package.json`, `pom.xml`, or `requirements.txt`. DepWatch checks every dependency against its registry, compares versions, and flags known vulnerabilities via OSV.dev — displayed in a React dashboard.

---

## Quick start (one command)

```bash
cp .env.example .env
# Edit .env and set JWT_SECRET to at least 32 random bytes:
#   openssl rand -base64 32
docker compose up --build
```

| Service | URL                    |
|---------|------------------------|
| UI      | http://localhost:5173  |
| API     | http://localhost:8080  |

---

## Architecture

```
React SPA ──HTTPS/JSON──> Spring Boot API ──> PostgreSQL
                              │
                              ├─> npm registry     (registry.npmjs.org)
                              ├─> PyPI             (pypi.org/pypi/{name}/json)
                              ├─> Maven Central    (repo1.maven.org)
                              └─> OSV.dev          (api.osv.dev/v1/querybatch)
```

### Ecosystem extensibility

Adding a new ecosystem (e.g. RubyGems) requires exactly two new classes:
- `ManifestParser` implementation — parses the manifest into `List<Dependency>`
- `RegistryClient` implementation — fetches the latest version

No other changes are needed. Both interfaces are auto-collected by Spring.

---

## Stack

| Layer    | Technology |
|----------|-----------|
| Backend  | Java 21, Spring Boot 3.3, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL 16, Flyway migrations |
| Cache    | Caffeine (6-hour TTL, up to 5 000 entries) |
| Frontend | React 19, Vite, TypeScript, TanStack Query, Recharts |
| Infra    | Docker Compose, GitHub Actions |

---

## Security checklist

Each item below is implemented and testable.

| # | Threat | Mitigation | Test |
|---|--------|------------|------|
| 1 | XXE via pom.xml | `DocumentBuilderFactory` with `disallow-doctype-decl=true`; rejects any DOCTYPE | `PomXmlParserTest#xxePayloadIsRejected` |
| 2 | Oversized upload | 1 MB limit in Spring (`max-file-size`) + extension allowlist in controller | `ProjectIntegrationTest#oversizedUploadIsRejected` |
| 3 | Input validation | Bean Validation on DTOs; package-name regex before any outbound URL | NpmClient validates names before URL construction |
| 4 | Brute-force login | Bucket4j rate limiter: 10 req/min on `/api/auth/login` → HTTP 429 | Manual test; unit test in `RateLimitFilter` |
| 5 | IDOR | `findByIdAndUserId` on every project route — returns 404, not 403 | `ProjectIntegrationTest#userBCannotReadUserAProject` |
| 6 | CORS | Single allowed origin from `CORS_ORIGIN` env var, never `*` | `CorsConfig` |
| 7 | Secret exposure | `JWT_SECRET` from env only; `.env` in `.gitignore` | `.gitignore`, `.env.example` |
| 8 | User enumeration | Same error message for unknown email and wrong password | `AuthService` |
| 9 | Dogfooding | Run DepWatch against `pom.xml` and `package.json`; `npm audit` in CI | `.github/workflows/ci.yml` |
| 10 | Path injection / SSRF | Package-name allowlist regex in every registry client | `NpmClientTest#rejectsInvalidPackageName` |
| 11 | Stack trace leaks | `GlobalExceptionHandler` returns RFC 9457 ProblemDetail, never a trace | All error responses |

---

## Tradeoffs

### Version range handling
Range specifiers (`^1.2.3`, `>=2.0 <3`, `~1.2`) are reduced to their lower numeric bound. We compare against the version the manifest declares, not what the resolver installed. This can produce false "behind" results when the installed version is newer than the range's lower bound. **Stretch goal:** parse lockfiles (`package-lock.json`, `Pipfile.lock`, etc.) to get installed versions.

### In-memory JWT
The access token is stored in a React module variable, not `localStorage`. An XSS bug cannot read it. The trade-off is that a page refresh logs the user out. **Upgrade path:** short-lived access token (15 min) + httpOnly `Secure` refresh cookie.

### Caching TTL
Registry responses are cached for 6 hours in Caffeine. This keeps registry calls low when many users scan the same popular packages, but means the dashboard may be up to 6 hours stale. The nightly rescan scheduler keeps stored data fresh even if users don't manually rescan.

### Pre-release versions
Pre-release labels (`1.0.0-beta.1`) are stripped for comparison. If a registry returns a pre-release as `latest`, the status may show UP_TO_DATE incorrectly. Filtering pre-releases from registry results is a future improvement.

---

## API reference

| Method | Path | Auth | Purpose |
|--------|------|------|---------|
| POST | `/api/auth/register` | — | Register, returns JWT |
| POST | `/api/auth/login` | — | Login, returns JWT |
| POST | `/api/projects` | ✓ | Multipart upload + scan |
| GET | `/api/projects` | ✓ | List projects with summary counts |
| GET | `/api/projects/{id}/dependencies` | ✓ | Dependency table (`?status=&vulnerable=`) |
| POST | `/api/projects/{id}/rescan` | ✓ | Refresh scan |
| DELETE | `/api/projects/{id}` | ✓ | Delete project |

---

## Development

### Backend

```bash
# Start Postgres
docker compose up db -d

# Run with hot reload
cd depwatch-api
JWT_SECRET="dev-secret-at-least-32-bytes-long!!!!" mvn spring-boot:run

# Tests
mvn verify
```

### Frontend

```bash
cd depwatch-ui
npm install
npm run dev      # http://localhost:5173
npm test         # Vitest
```

---

## CI

GitHub Actions runs on every push to `main` / `develop`:
- `mvn verify` (includes Testcontainers integration tests)
- `npm test --run` + `npm audit --audit-level=high`
- Docker builds for both services

See `.github/workflows/ci.yml`.
