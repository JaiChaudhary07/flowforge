# FlowForge

Self-hosted developer toolkit for distributed priority job queues — built with **Spring Boot 3.3**, **MySQL 8**, **Redis Streams**, **WebSockets (STOMP)**, **JWT + API Keys**, **React + Vite**, and **k6**.

## Features
- **Priority Redis Streams (`HIGH`, `DEFAULT`, `LOW`)** with consumer groups, automatic retries, and a **Dead Letter Queue (DLQ)**.
- **Pluggable Job Handlers**: built-in `email`, `report` (numeric stats + live queue snapshot), and `webhook` (real HTTP GET/POST) handlers.
- **API Keys (`ff_live_...`)**: create/revoke SHA-256 hashed keys for server-to-server calls via `X-API-Key` or `Authorization: Bearer`.
- **Developer Console UI**:
  - **Jobs tab**: quick presets, live WebSocket status, search (`type`, `payload`, `ID`), execution duration (`ms`), saved `Result` / `Last Error`, and **Copy as cURL**.
  - **Queues & DLQ tab**: live Redis Stream inspector (`XLEN`, pending count, recent entries) + **Retry All DLQ** / **Clear DLQ**.
  - **API Keys & SDK tab**: key management + ready-to-copy **cURL**, **JavaScript**, and **Python** snippets.

## Option A — Local Dev Mode
1. **Start MySQL & Redis:**
   ```powershell
   docker compose up -d --wait
   ```
2. **Run Backend** (IntelliJ IDEA `FlowForgeApplication` or Maven):
   ```powershell
   cd backend
   mvn spring-boot:run
   ```
3. **Run Frontend:**
   ```powershell
   cd frontend
   npm.cmd install
   npm.cmd run dev
   ```
   - Dashboard: `http://localhost:5173`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

## Option B — Full-Stack Docker Compose (one command)
Starts MySQL, Redis, Backend (`:8080`), and Nginx Frontend (`:3000`):
```powershell
docker compose --profile full up -d --build
```
- Dashboard: `http://localhost:3000`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## API Key Example
```bash
curl -X POST "http://localhost:8080/api/jobs" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: ff_live_YOUR_API_KEY" \
  -d '{"type":"report","priority":"HIGH","maxRetries":3,"payload":"{\"title\":\"Daily Snapshot\"}"}'
```

## Key Endpoints
| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/auth/register` | Public | Register a new user |
| POST | `/api/auth/login` | Public | Log in and get JWT |
| GET | `/api/auth/me` | JWT / API Key | Current user profile |
| GET/POST | `/api/api-keys` | JWT / API Key | List or create API keys |
| DELETE | `/api/api-keys/{id}` | JWT / API Key | Revoke an API key |
| POST | `/api/jobs` | JWT / API Key | Submit a job |
| GET | `/api/jobs?status=&q=` | JWT / API Key | List / search jobs |
| GET | `/api/jobs/{id}` | JWT / API Key | Job details (payload, result, error, duration) |
| POST | `/api/jobs/{id}/cancel` | JWT / API Key | Cancel a job |
| POST | `/api/jobs/{id}/retry` | JWT / API Key | Retry a FAILED/DLQ/CANCELLED job |
| GET | `/api/monitoring/metrics` | JWT / API Key | DB & Redis stream metrics |
| GET | `/api/monitoring/streams` | JWT / API Key | Live Redis Stream inspector |
| GET | `/api/monitoring/dlq` | JWT / API Key | List DLQ jobs |
| POST | `/api/monitoring/dlq/{id}/requeue` | JWT / API Key | Requeue one DLQ job |
| POST | `/api/monitoring/dlq/retry-all` | JWT / API Key | Retry all DLQ jobs |
| DELETE | `/api/monitoring/dlq` | JWT / API Key | Clear all DLQ jobs |
