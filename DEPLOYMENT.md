# Deploying FlowForge to Railway (Recommended)

FlowForge is pre-configured for **Railway** because Railway provides managed **MySQL**, managed **Redis**, Docker **Spring Boot**, and **Nginx React** in one project.

## Step 1 — Push to GitHub
Create a new empty repository on GitHub, then from `d:\flowforge`:
```powershell
git remote add origin https://github.com/<your-username>/flowforge.git
git branch -M main
git push -u origin main
```

## Step 2 — Create a Railway Project with MySQL & Redis
1. Go to [railway.com](https://railway.com) → **New Project** → **Deploy from GitHub repo** → choose `flowforge`.
2. Add databases inside the same project:
   - **+ New → Database → Add MySQL**
   - **+ New → Database → Add Redis**

## Step 3 — Configure the `backend` Service
1. **+ New → GitHub Repo** → select `flowforge`.
2. Open **Settings**:
   - **Root Directory:** `/backend`
   - *(It automatically detects `backend/Dockerfile` and `backend/railway.json` with healthcheck `/api/health`.)*
3. Open **Variables** and add:
   ```env
   MYSQLHOST=${{MySQL.MYSQLHOST}}
   MYSQLPORT=${{MySQL.MYSQLPORT}}
   MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}
   MYSQLUSER=${{MySQL.MYSQLUSER}}
   MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}
   REDISHOST=${{Redis.REDISHOST}}
   REDISPORT=${{Redis.REDISPORT}}
   REDISPASSWORD=${{Redis.REDISPASSWORD}}
   JWT_SECRET=<generate a random 32-byte base64 string>
   CORS_ALLOWED_ORIGINS=https://*.up.railway.app
   ```
   Generate `JWT_SECRET` in PowerShell:
   ```powershell
   [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
   ```
4. Under **Settings → Networking**, click **Generate Domain** (for Swagger UI & direct API access).

## Step 4 — Configure the `frontend` Service
1. **+ New → GitHub Repo** → select `flowforge`.
2. Open **Settings**:
   - **Root Directory:** `/frontend`
   - *(Automatically detects `frontend/Dockerfile` and `frontend/railway.json`.)*
3. Open **Variables** and add:
   ```env
   BACKEND_URL=http://${{backend.RAILWAY_PRIVATE_DOMAIN}}:${{backend.PORT}}
   ```
   *(Replace `backend` if your backend service has a different name. If private networking is unavailable, set `BACKEND_URL=https://<your-backend-domain>`.)*
4. Under **Settings → Networking**, click **Generate Domain**.

## Step 5 — Verify Live Deployment
- Open `https://<your-frontend-domain>` → register your first account!
- Check navbar badge shows **`Live`** (WebSocket `wss://` proxied automatically through Nginx).
- Open `https://<your-backend-domain>/api/health` → `{"status":"UP",...}`.
- Tighten `CORS_ALLOWED_ORIGINS` on `backend` to your exact frontend domain (`https://<your-frontend-domain>`) once live.

---

### Alternative: Self-Hosted VPS with Docker Compose
```bash
git clone <your-repo-url> flowforge && cd flowforge
cp .env.example .env   # edit JWT_SECRET and CORS_ALLOWED_ORIGINS
docker compose --profile full up -d --build
```
Frontend runs on port `3000`, backend on `8080`. Put Caddy, Nginx, or Cloudflare in front for HTTPS.
