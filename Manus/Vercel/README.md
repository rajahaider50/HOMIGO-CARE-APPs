# Vercel Setup Guide for Manus AI

- **Vercel Project:** `homigocare-complete-admin`
- **Account (Chrome Browser):** `rajahaider50`
- **Root Directory:** `admin`
- **Git Integration:** `rajahaider50/HOMIGO-CARE-APPs`, branch `main`
- **Canonical Production URL:** `https://homigocare-complete-admin.vercel.app`
- **Latest Verified Deployment:** `dpl_A4fGHTJaDeW5eDUSUFPEBDp2xCzc` (`READY`)

---

## 1. Public Endpoints vs. Protected Admin Endpoints

1. **Live Installer (`HTTP 200` Verified):** `https://homigocare-complete-admin.vercel.app/install.html` serves the Installation Wizard landing page cleanly and links into `/admin/login?next=%2Fadmin%2Fintegrations`.
2. **Protected Health Check (`HTTP 403` Unauthenticated Expected):** Calling `GET https://homigocare-complete-admin.vercel.app/api/health` without an Admin Bearer ID token intentionally returns `HTTP 403` with `"Admin role claim required."`. **Do not remove or weaken this check.**
3. **Deployment Protection (SSO):** Keep Vercel Authentication / SSO Protection disabled on Production so mobile APKs (`/api/otp/*`, `/api/upload/*`, `/api/auth/session-role`) receive JSON instead of a Vercel SSO HTML page.
4. **Authenticated Admin Login & `/api/health` Smoke Check:** **PENDING** (sign in via `https://homigocare-complete-admin.vercel.app/admin/login`, verify `{ role: "admin" }`, and inspect authenticated `/api/health` + Integrations status).

---

## 2. Required Vercel Environment Variables (Names Only — Zero Secrets in Git)

Set these in **Vercel -> `homigocare-complete-admin` -> Settings -> Environment Variables** (Production, Preview, Development). Never store real credentials, private keys, or passwords in Git.

| Variable Name | Scope | Value / Notes |
| --- | --- | --- |
| `FIREBASE_PROJECT_ID` | Server | `gen-lang-client-0790075532` |
| `FIREBASE_CLIENT_EMAIL` | Server (Sensitive) | Service account `client_email` |
| `FIREBASE_PRIVATE_KEY` | Server (Sensitive) | Service account PEM private key (`\n` escaped) |
| `FIREBASE_DATABASE_ID` | Server | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` |
| `FIREBASE_DATABASE_URL` | Server | `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app` |
| `ADMIN_EMAIL` | Server | `admin@gmail.com` |
| `ADMIN_EMAILS` | Server | `admin@gmail.com,admin@homigocare.pk` |
| `ADMIN_PASSWORD` | Server (Sensitive) | Admin account password (Vercel Env only) |
| `BOOTSTRAP_SECRET` | Server (Sensitive) | Random 32+ char hex secret for `/api/bootstrap` |
| `OTP_SALT` | Server (Sensitive) | Random 32+ char hex salt for OTP hashing |
| `CLOUDINARY_CLOUD_NAME` | Server | `dv3auxvfg` |
| `CLOUDINARY_API_KEY` | Server (Sensitive) | From Cloudinary Console |
| `CLOUDINARY_API_SECRET` | Server (Sensitive) | From Cloudinary Console |
| `EMAILJS_SERVICE_ID` | Server | `service_s0rzl1u` (or `service_822suop`) |
| `EMAILJS_TEMPLATE_ID` | Server | `template_ikwx20n` (or `template_pb7ehva`) |
| `EMAILJS_PUBLIC_KEY` | Server | EmailJS public key |
| `EMAILJS_PRIVATE_KEY` | Server (Sensitive) | EmailJS private key |
| `VITE_FIREBASE_API_KEY` | Public (Client) | From Firebase Web App config |
| `VITE_FIREBASE_AUTH_DOMAIN` | Public (Client) | `gen-lang-client-0790075532.firebaseapp.com` |
| `VITE_FIREBASE_PROJECT_ID` | Public (Client) | `gen-lang-client-0790075532` |
| `VITE_FIREBASE_DATABASE_URL` | Public (Client) | `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app` |
| `VITE_FIREBASE_APP_ID` | Public (Client) | From Firebase Web App config |
| `VITE_FIREBASE_DATABASE_ID` | Public (Client) | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` |

> **WhatsApp Note:** WhatsApp integration remains **deferred** and stays in Demo Mode (`123456`). Do **not** activate live WhatsApp (`WHATSAPP_BASE_URL` / `WHATSAPP_TOKEN`) until explicitly reopened by the project owner.

---

## 3. Redeploy & Verify Auto-Initialization

1. After confirming all environment variables match the selected free-tier Firestore database (`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`) and Singapore RTDB URL, redeploy `main` if any variable was updated.
2. Open `https://homigocare-complete-admin.vercel.app/install.html` or `/admin/login`.
3. Sign in with `admin@homigocare.pk` or `admin@gmail.com` (using credentials stored in Firebase Auth / Vercel Env, never in source).
4. Authenticated Admin login & `/api/health`, Cloudinary upload test, and EmailJS test email remain **PENDING** until executed live.
