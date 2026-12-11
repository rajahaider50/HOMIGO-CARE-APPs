# Vercel Setup Guide for Manus AI

- **Vercel Project:** `homigocare-complete-admin`
- **Account (Chrome Browser):** `rajahaider50`
- **Root Directory:** `admin`
- **Git Integration:** `rajahaider50/complete-Apps`, branch `main`
- **Canonical Production URL:** `https://homigocare-complete-admin-rajahaider50.vercel.app`

---

## 1. Critical Fix: Disable Vercel Deployment Protection (SSO)

By default, preview/team protection intercepts `/api/*` requests with a Vercel Authentication HTML page (`401` + `_vercel_sso` HTML). **Mobile APKs (`patient` and `professional`) and `/api/otp/*` cannot authenticate through a Vercel SSO browser screen.**

Using **Manus's Chrome browser** (signed into `rajahaider50` on `https://vercel.com`):
1. Open **`homigocare-complete-admin` -> Settings -> Deployment Protection**.
2. Under **Vercel Authentication**, disable protection for **Production** (or set Protection to **Disabled** / allow Standard Protection bypass for public API & Admin login; note Admin endpoints already enforce Firebase Auth ID tokens + `role: 'admin'`).
3. Save changes and verify in a clean incognito fetch:
   ```bash
   curl -i https://homigocare-complete-admin-rajahaider50.vercel.app/api/otp/send \
     -H "Content-Type: application/json" \
     -d '{"phone":"03001234567","role":"patient"}'
   ```
   Expected result: JSON `{ "demo": true, ... }`, **never** HTML containing `Vercel Authentication`.

---

## 2. Required Vercel Environment Variables

Set these in **Vercel -> Project Settings -> Environment Variables** (Production, Preview, Development). **Never commit actual secrets or passwords to git.**

| Variable | Visibility | Value / Notes |
| --- | --- | --- |
| `FIREBASE_PROJECT_ID` | Server | `gen-lang-client-0790075532` |
| `FIREBASE_CLIENT_EMAIL` | Server (Sensitive) | Service account `client_email` |
| `FIREBASE_PRIVATE_KEY` | Server (Sensitive) | Service account PEM private key (keep `\n` newlines) |
| `FIREBASE_DATABASE_ID` | Server | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (Firebase-reported `freeTier: true`) |
| `FIREBASE_DATABASE_URL` | Server | `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app` |
| `ADMIN_EMAIL` | Server | `admin@gmail.com` |
| `ADMIN_EMAILS` | Server | `admin@gmail.com,admin@homigocare.pk` |
| `ADMIN_PASSWORD` | Server (Sensitive) | Enter the private admin password set in Firebase Auth (never commit in git) |
| `BOOTSTRAP_SECRET` | Server (Sensitive) | Random 32+ char hex secret for `/api/bootstrap` |
| `OTP_SALT` | Server (Sensitive) | Random 32+ char hex salt for OTP hashing |
| `CLOUDINARY_CLOUD_NAME` | Server | `dv3auxvfg` |
| `CLOUDINARY_API_KEY` | Server (Sensitive) | From Cloudinary Console |
| `CLOUDINARY_API_SECRET` | Server (Sensitive) | From Cloudinary Console (rotate if previously exposed) |
| `EMAILJS_SERVICE_ID` | Server | `service_s0rzl1u` (or `service_822suop`) |
| `EMAILJS_TEMPLATE_ID` | Server | `template_ikwx20n` (or `template_pb7ehva`) |
| `EMAILJS_PUBLIC_KEY` | Server | EmailJS public key |
| `EMAILJS_PRIVATE_KEY` | Server (Sensitive) | EmailJS private key (Server-side security enabled) |
| `WHATSAPP_BASE_URL` | Server | `https://whatsapp-otp.bot-keep.xyz` |
| `WHATSAPP_TOKEN` | Server (Sensitive) | Bot-Keep `x-api-key` when supplied |
| `VITE_FIREBASE_API_KEY` | Public (Client) | From Firebase Web App config |
| `VITE_FIREBASE_AUTH_DOMAIN` | Public (Client) | `gen-lang-client-0790075532.firebaseapp.com` |
| `VITE_FIREBASE_PROJECT_ID` | Public (Client) | `gen-lang-client-0790075532` |
| `VITE_FIREBASE_DATABASE_URL` | Public (Client) | Same verified RTDB URL as `FIREBASE_DATABASE_URL` |
| `VITE_FIREBASE_APP_ID` | Public (Client) | From Firebase Web App config |
| `VITE_FIREBASE_DATABASE_ID` | Public (Client) | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (Firebase-reported `freeTier: true`) |

---

## 3. Redeploy & Verify Auto-Initialization

Firebase billing must remain disabled. This project intentionally uses Spark-compatible Auth/Firestore/RTDB where available, Cloudinary for uploads, and no Firebase Storage or Cloud Functions. The selected Firestore database is configured above, but its live rules/index access must be verified after redeploy.

1. After editing environment variables, trigger **Deployments -> Redeploy** (latest commit on `main`) so `VITE_*` variables bake into the Admin bundle and API routes pick up updated secrets.
2. Open `https://homigocare-complete-admin-rajahaider50.vercel.app/admin/login` in Chrome and sign in with `admin@gmail.com`.
3. `POST /api/admin/ensure-session` automatically:
   - Verifies `admin@gmail.com` against `ADMIN_EMAIL` / `ADMIN_EMAILS`.
   - Assigns `{ role: 'admin' }` custom claim if missing.
   - Idempotently seeds missing `admins/{uid}`, `settings/app`, `settings/integrations`, `config/cities`, `config/specialties`, and `counters/stats` without clobbering user customizations.
4. Check the built-in **Console** pill (bottom-right) or header button if any error appears, copy the full diagnostic report if needed, and check `/admin/integrations` for green connection statuses.
