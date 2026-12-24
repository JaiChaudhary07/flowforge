# Deploying FlowForge for $0/month (Free Stack)

This stack uses genuinely free tiers (no credit card required on TiDB Cloud, Aiven Valkey, Render Free, or Vercel Hobby):

| Layer | Service | Why |
|-------|---------|-----|
| **MySQL Database** | **TiDB Cloud Starter** (`tidbcloud.com`) | 5 GiB free, MySQL wire-compatible |
| **Redis (Streams)** | **Aiven for Valkey** (`aiven.io`) | 1 GB RAM free, no daily command cap |
| **Backend (Docker)** | **Render** (`render.com` Free Web Service) | Runs `backend/Dockerfile` with `/api/health` |
| **Frontend (React)** | **Vercel** (`vercel.com` Hobby) | Fast CDN + HTTPS, deploys from `frontend/` |

---

## Step 1 — Create Free MySQL Database (TiDB Cloud Starter)
1. Sign up at [tidbcloud.com](https://tidbcloud.com) → **Create Cluster** → choose **Starter** (Free).
2. Click **Connect** → copy **Host**, **Port** (`4000`), **Username**, and **Password**.
3. Your JDBC URL will be:
   ```text
   jdbc:mysql://<HOST>:4000/flowforge?sslMode=VERIFY_IDENTITY&useSSL=true&enabledTLSProtocols=TLSv1.2,TLSv1.3
   ```
   *(If `flowforge` database doesn't exist yet, create it once in TiDB SQL Editor: `CREATE DATABASE flowforge;`)*

## Step 2 — Create Free Redis / Valkey (Aiven)
1. Sign up at [aiven.io](https://aiven.io) → **Create Service** → choose **Valkey** → **Free** plan (1 GB RAM).
2. Once **Running**, copy **Host**, **Port**, and **Password** (note: Valkey on Aiven requires SSL/TLS!).

## Step 3 — Deploy Backend on Render (Free Web Service)
1. Sign up at [render.com](https://render.com) → **New +** → **Web Service**.
2. Connect GitHub repo **`JaiChaudhary07/flowforge`**.
3. Configure:
   - **Root Directory:** `backend`
   - **Runtime:** `Docker` *(auto-detects `backend/Dockerfile`)*
   - **Instance Type:** `Free`
   - **Health Check Path:** `/api/health`
4. Add **Environment Variables**:
   ```env
   SPRING_DATASOURCE_URL=jdbc:mysql://<TIDB_HOST>:4000/flowforge?sslMode=VERIFY_IDENTITY&useSSL=true&enabledTLSProtocols=TLSv1.2,TLSv1.3
   SPRING_DATASOURCE_USERNAME=<TIDB_USER>
   SPRING_DATASOURCE_PASSWORD=<TIDB_PASSWORD>
   SPRING_DATA_REDIS_HOST=<AIVEN_VALKEY_HOST>
   SPRING_DATA_REDIS_PORT=<AIVEN_VALKEY_PORT>
   SPRING_DATA_REDIS_PASSWORD=<AIVEN_VALKEY_PASSWORD>
   SPRING_DATA_REDIS_SSL_ENABLED=true
   JWT_SECRET=<paste your generated 32-byte base64 secret>
   CORS_ALLOWED_ORIGINS=https://*.vercel.app
   ```
5. Click **Create Web Service**. Once live, copy its URL (e.g., `https://flowforge-backend.onrender.com`) and verify `/api/health` returns `{"status":"UP"}`.

## Step 4 — Deploy Frontend on Vercel (Free Hobby)
1. Sign up at [vercel.com](https://vercel.com) → **Add New → Project** → import **`JaiChaudhary07/flowforge`**.
2. Configure:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Vite`
3. Add **Environment Variables** (replace with your real Render URL):
   ```env
   VITE_API_BASE_URL=https://<your-render-backend>.onrender.com
   VITE_WS_URL=wss://<your-render-backend>.onrender.com/ws
   ```
4. Click **Deploy**.
5. *(Recommended)* Back in Render, tighten `CORS_ALLOWED_ORIGINS` to your exact Vercel URL (`https://<your-app>.vercel.app`).

*(Note: Render's free backend sleeps after 15 minutes of inactivity — the first request after sleep takes ~30–60s to wake up.)*

---

## Alternative: Railway Paid ($5/mo) or Self-Hosted VPS
If you ever switch to Railway later, `backend/railway.json` and `frontend/railway.json` remain in the repo, and `docker compose --profile full up -d --build` works on any Docker VPS.
