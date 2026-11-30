# Production Deployment Preparation (Provider-Neutral)

Provider selection required before actual deployment.

This document records the deployment contract only. It does not select a cloud
provider, create cloud resources, or contain real credentials or production
URLs.

## 1. Target architecture

```text
React/Vite static frontend (dist/)
        ↓ HTTPS + JWT
Spring Boot REST API (werabe-api executable JAR)
        ↓ Spring Security/JWT
werabe-core
        ↓ Spring DataSource / HikariCP
Cloud MySQL

werabe-desktop remains a separate JavaFX application.
It is not merged into the API and is not part of the web deployment.
```

## 2. Required values

No production hostname, URL, username, password, or secret is stored in this
repository. Supply all real values through the deployment environment.

### DATABASE

| Item | Requirement |
| --- | --- |
| Hostname | Provider-supplied MySQL-compatible host. No value is committed. |
| Port | Provider-supplied. MySQL default is `3306`, but hosted providers may assign another port. |
| Database name | `werabe_inventory`, as defined by `database/werabe_inventory.sql`. |
| Username | Provider-created application user; supply through `WERABE_DB_USER`. |
| Password | Provider-created application password; supply through `WERABE_DB_PASSWORD`. |
| JDBC URL format | `jdbc:mysql://<DB_HOST>:<DB_PORT>/werabe_inventory` plus any TLS/SSL parameters required by the provider. Supply the complete value through `WERABE_DB_URL`. |

### BACKEND

| Item | Requirement |
| --- | --- |
| Java | JDK 21. Do not downgrade. |
| Build | `./mvnw -f werabe-inventory-parent/pom.xml clean package` (POSIX) or `.\mvnw.cmd -f werabe-inventory-parent/pom.xml clean package` (Windows). |
| Built artifact | `werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar` |
| Start | `java -jar werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar` with the environment variables below set by the provider. |
| Port | Configurable with `SERVER_PORT`; local default is `18080`. Production should set the value expected by the backend host/provider. |
| Database access | Spring `DataSource` → `DatabaseConfig` → `SpringConnectionProvider` → `werabe-core` DAOs. The API must not use desktop `DatabaseConnection` or `SessionManager`. |

### FRONTEND

| Item | Requirement |
| --- | --- |
| Build-time variable | `VITE_API_BASE_URL` — exact HTTPS base URL of the deployed API. |
| Build | `npm ci && npm run build` |
| Output | `dist/` |
| Production behavior | Production builds fail fast if `VITE_API_BASE_URL` is missing. `http://localhost:18080` is a development-only fallback and must not be used as the production value. |

## 3. Backend environment variables

Required at backend runtime:

- `WERABE_DB_URL`
- `WERABE_DB_USER`
- `WERABE_DB_PASSWORD`
- `WERABE_JWT_SECRET` — minimum 32 UTF-8 bytes; enforced at startup.

Optional:

- `WERABE_JWT_EXPIRATION_MS` — default `86400000`.
- `WERABE_CORS_ALLOWED_ORIGINS` — exact deployed frontend origin(s), comma-separated.
- `SERVER_PORT` — default `18080`.
- `WERABE_DB_POOL_MAX` — default `10`.
- `WERABE_DB_POOL_MIN` — default `2`.
- `WERABE_DB_TIMEOUT_MS` — default `30000`.

Rules:

- These `WERABE_*` values are backend-only.
- Never prefix them with `VITE_`; Vite variables are public in browser bundles.
- Never commit real values.
- Never add a real `.env` file to Git. `.gitignore` excludes `.env*` except `.env.example`.
- No production DB password, JWT secret, private key, or JDBC URL belongs in frontend source or generated assets.

## 4. CORS

`WERABE_CORS_ALLOWED_ORIGINS` must contain the exact deployed frontend origin
once that URL is known, for example a provider-assigned HTTPS origin. Do not use
wildcard `*`, paths, query strings, or userinfo. The current source rejects
wildcards and non-origin values.

The final value cannot be supplied until the frontend deployment URL exists.
Provider selection and that URL are still required.

## 5. Database deployment preparation

`database/werabe_inventory.sql` is a fresh-database initialization script. It:

- creates `werabe_inventory` with `CREATE DATABASE IF NOT EXISTS`;
- selects it with `USE werabe_inventory`;
- disables foreign key checks during rebuild;
- runs many `DROP TABLE IF EXISTS` statements;
- recreates tables and inserts schema seed accounts/data.

It contains no server hostname, database password, JWT secret, or cloud
credential. However, because it drops application tables, it is destructive.
Do **not** run it against an existing production database. Verify the target
host/database first, take a backup if any existing data matters, and use it only
for a fresh database.

Generic import command (replace placeholders with provider-supplied values):

```bash
mysql -h <DB_HOST> -P <DB_PORT> -u <ADMIN_USER> -p < database/werabe_inventory.sql
```

PowerShell equivalent:

```powershell
Get-Content database/werabe_inventory.sql -Raw | mysql -h <DB_HOST> -P <DB_PORT> -u <ADMIN_USER> -p
```

After initialization, create a least-privilege application user outside the
repository and supply its credentials only through `WERABE_DB_USER` and
`WERABE_DB_PASSWORD`. The README documents published initial seed passwords;
rotate those accounts before exposing the system to production users.

## 6. Deployment sequence

1. Select the actual database, backend, and frontend providers.
2. Provision a fresh MySQL-compatible database and import the schema as above.
3. Create the application DB user and set backend environment variables.
4. Build the API with the Maven Wrapper.
5. Start the API and verify `/api/health` and `/api/health/db`.
6. Determine the deployed frontend origin and set
   `WERABE_CORS_ALLOWED_ORIGINS` to that exact value.
7. Set `VITE_API_BASE_URL` to the real deployed API base URL in the frontend
   build environment, then run `npm run build`.
8. Deploy the generated `dist/` directory as a static site.
9. Verify login, protected routes, CORS, and error responses against the real
   deployment. Do not claim deployment success until these checks pass.

## 7. Health endpoints

These endpoints remain public:

- `GET /api/health` → `200` when the API is running.
- `GET /api/health/db` → `200` when DB is available, `503` when unavailable.
- `POST /api/auth/login` → authentication endpoint.

All other `/api/**` routes require authentication.

## 8. Current status

This repository currently has no `vercel.json`, `render.yaml`, `railway.json`,
Dockerfile, `docker-compose.yml`, or committed production URL. No provider is
selected, no cloud database has been created, and no deployment has been
performed.

Provider selection required before actual deployment.
