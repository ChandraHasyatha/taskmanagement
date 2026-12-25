# Task Manager API — System Design Day 2

This project extends the existing Spring Boot task API with JWT authentication, task ownership, idempotent task creation, cursor pagination, a database-backed email outbox, a fake email provider, retry/dead-job handling, rate limiting, and an NGINX front door. The application remains a modular monolith and uses its existing MySQL database; no external message broker is used.

## Architecture

```text
Postman / curl
      |
    NGINX :8080  -- forwards Authorization and proxy headers
      |
Spring Boot :8080 -- JWT validation, ownership, token-bucket limit
      |                         |
      |                         +-- /mock/email (open fake provider)
      |
MySQL -- users, tasks, task_idempotency, email_jobs
                     |
              scheduled worker (10 jobs per tick)
                     |
               fake email provider
```

`POST /api/auth/register` and `/api/auth/login` are the credential-based exceptions needed to obtain a token. Other `/api/**` routes require a signed bearer token. Passwords are stored as PBKDF2 hashes. The authenticated subject is the existing user ID. Task ownership comes from that subject; body `userId` values do not determine ownership. A cross-user task lookup returns 404. Configure administrator IDs with `ADMIN_USER_IDS`; only those users receive an `ADMIN` role in newly issued JWTs.

## Local configuration and startup (Windows)

1. Copy `.env.example` to `.env` and set `MYSQL_TEST_ROOT_PASSWORD` and `JWT_SECRET`. Generate a JWT secret in PowerShell:

   ```powershell
   $bytes = [byte[]]::new(48)
   [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```

2. Start all services:

   ```powershell
   docker compose up --build -d
   docker compose ps
   docker compose logs -f taskmanager-api
   ```

   NGINX is the public entry point at `http://localhost:8080`. MySQL is available on host port 3308 for local inspection. The persistent Compose volume keeps data across restarts.

3. Register demo accounts once using the collection at [postman/taskmanager-day2.postman_collection.json](postman/taskmanager-day2.postman_collection.json), or call:

   ```powershell
   $body = @{ name = 'Demo User A'; email = 'demo-a@example.com'; password = 'replace-with-a-long-password' } | ConvertTo-Json
   Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/register -ContentType 'application/json' -Body $body
   ```

   Registration returns `userId` and a fresh access token. Log in later with `POST /api/auth/login` to get a new token. Passwords must be 12–128 characters.

4. Set `ADMIN_USER_IDS` in `.env` to the registered administrator ID, then restart the API and log in again so the token contains the admin role:

   ```powershell
   docker compose up -d --force-recreate taskmanager-api
   ```

To run the API outside Docker, start MySQL and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET`, then use Java 27:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-27.0.1.1'
$env:DB_URL = 'jdbc:mysql://localhost:3308/taskmanager_demo'
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = '<your local mysql password>'
$env:JWT_SECRET = '<your 32+ byte random secret>'
.\mvnw.cmd spring-boot:run
```

For this direct mode, NGINX can be started separately with `docker compose up -d nginx`; it proxies to the Compose API service, so normal demonstrations should use the full Compose stack.

## Main API routes

| Method and path | Purpose | Auth |
|---|---|---|
| `POST /api/auth/register` | Create a user with a password and receive a JWT | Public credential setup |
| `POST /api/auth/login` | Verify email/password and receive a JWT | Public credential login; rate limited by IP |
| `POST /api/tasks` | Create a task and email outbox job | Bearer JWT + `Idempotency-Key: <UUID>` |
| `GET /api/tasks?limit=20&after=<id>&status=TODO` | Newest-first, owner-scoped keyset page | Bearer JWT |
| `GET /api/tasks/{id}` | Read own task | Bearer JWT |
| `PUT /api/tasks/{id}` | Update own task; owner cannot be changed by body | Bearer JWT |
| `PATCH /api/tasks/{id}/status` | Update own task status | Bearer JWT |
| `DELETE /api/tasks/{id}` | Delete own task | Bearer JWT |
| `/api/users/**` | Existing user CRUD, restricted to authenticated identity on reads/updates/deletes | Bearer JWT |
| `POST /mock/email` | Fake provider with configured delay/failure rate and idempotent key | Public mock endpoint |
| `GET /api/admin/jobs?status=DEAD` | List jobs by status | Bearer JWT with `ADMIN` role |
| `POST /api/admin/jobs/{id}/retry` | Requeue a DEAD job with attempts reset | Bearer JWT with `ADMIN` role |
| `GET /health` | NGINX/API health probe | Public |

The page response is `{ "items": [...], "nextCursor": "..." }`; `nextCursor` is `null` on the final page. Limits default to 20 and are clamped to 1–100. Keyset queries use `id < after` and descending IDs, so newly created tasks do not shift later pages.

Idempotency records store a SHA-256 request fingerprint and task ID for 24 hours. A repeated key/body returns the original task with 201; a changed body returns 422. A unique database key resolves simultaneous inserts, and the losing transaction is read back after rollback.

Task creation, the email job, and the idempotency record commit together. The worker leases at most 10 due jobs every second, calls the fake provider outside the task request, and uses the job ID as the provider idempotency key. Failure delays are 2, 4, 8, and 16 seconds; the fifth failure marks the job DEAD. Manual retry resets its attempts. The fake provider settings are `MOCK_EMAIL_FAILURE_RATE` (0–1) and `MOCK_EMAIL_DELAY_MS`.

Rate limiting uses an in-memory token bucket keyed by user ID for authenticated APIs and client IP for registration/login. Defaults are 120 requests per minute and a burst of 30. Rejections return 429 with `Retry-After`, `X-RateLimit-Limit`, and `X-RateLimit-Remaining`. This counter is local to one API process; multiple replicas would require a shared counter store or gateway-level enforcement.

## Demonstration and tests

- Import the Postman collection, set password and admin variables, and run registration once for User A and User B. Log in for fresh tokens. Create a task for each user; use User B’s token against User A’s task to demonstrate isolation.
- Use the same `Idempotency-Key` and request body three times, then run parallel creates from a terminal. All successful responses should have one task ID.
- Generate invalid JWTs for Postman with the same server secret:

  ```powershell
  $env:JWT_SECRET = '<same secret used by the API>'
  $expired = python .\scripts\generate-jwt.py --user-id 1
  $wrongIssuer = python .\scripts\generate-jwt.py --user-id 1 --issuer wrong-day2-issuer --lifetime-seconds 600
  ```

  Put the values in the collection’s `expiredToken` and `wrongIssuerToken` variables. Both requests should return 401.
- To force DEAD jobs, set `MOCK_EMAIL_FAILURE_RATE=1.0`, recreate the API, create a task, and watch logs. Set the rate to `0.0`, recreate, and retry the job as an administrator.
- Run parallel idempotency and rate-limit checks in PowerShell 7:

  ```powershell
  .\scripts\concurrent-api.ps1 -Token '<fresh bearer token>' -ConcurrentCreates 20 -RateLimitRequests 80
  ```

Run the complete Maven and JaCoCo gate using the installed Java 27 JDK:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-27.0.1.1'
$env:Path = $env:JAVA_HOME + '\bin;' + $env:Path
.\mvnw.cmd clean verify
```

The JaCoCo line and branch minimums remain 100%. Existing tests are retained. `target/site/jacoco/index.html` contains the generated report.

## Existing CI

The existing Maven/JaCoCo and commit/PR validation workflows remain in place. Docker publishing remains configured for the existing repository workflow; it depends on its current GitHub secrets. This local task does not claim a registry push or external deployment.
