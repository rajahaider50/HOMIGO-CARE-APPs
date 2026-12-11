# HOMIGO CARE — Master Operations & Integration Guide for Manus AI

This folder is the **single operational playbook for Manus AI** to finish verifying every live cloud service, permission, database rule, Vercel variable, and Android APK secret for **HOMIGO CARE**.

---

## Non-Negotiable Architecture & Billing Constraints

1. **Firebase Spark / No-Cost Only:** Billing and Blaze must remain disabled. Never propose or enable Blaze.
2. **No Firebase Storage & No Cloud Functions:** Cloudinary is the sole file/document upload provider (server-signed via Vercel API `/api/upload/*`).
3. **Selected Free-Tier Firestore Database Only:** Use `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (`freeTier: true`, `asia-south1`). Do **not** revert to older databases (`ai-studio-android-homigoca-24b3df66-dda1-4227-8dd0-2416c1259fb7` or `ai-studio-android-homigoca-7bf03142-f9ce-49fe-9bbf-4edb71dbafcb`, which report `freeTier: false`).
4. **Protected RTDB Root:** Preserve `.read: false` and `.write: false` at the RTDB root in `firebase/database.rules.json` (unauthenticated root reads returning HTTP `401 Permission denied` are expected).
5. **Protected Admin Health Endpoint:** Preserve Firebase Auth + `{ role: "admin" }` enforcement on `/api/health` (unauthenticated `/api/health` returning HTTP `403` `"Admin role claim required."` is expected).
6. **WhatsApp Deferred:** WhatsApp gateway integration remains deferred in Demo Mode (`123456`) and must **not** be activated until explicitly reopened by the owner.
7. **Zero Secrets in Git:** Never commit passwords, service-account JSON, private keys, API secrets, or tokens. Store secrets only in **Vercel Environment Variables**, **GitHub Actions Secrets**, or Admin **Integrations (`secrets/*`)**.

---

## Verified Live Project Identifiers

| Component | Value / Status |
| --- | --- |
| Firebase Project ID | `gen-lang-client-0790075532` (Owner: `aunabbas42201@gmail.com`) |
| Selected Free-Tier Firestore Database ID | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (`freeTier: true`) |
| Firestore Region | `asia-south1` |
| Realtime Database URL | `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app` |
| Vercel Project | `homigocare-complete-admin` (Root dir: `admin`) |
| Canonical Production URL | `https://homigocare-complete-admin.vercel.app` |
| Production API Base URL | `https://homigocare-complete-admin.vercel.app/api` |
| Live Installer Route | `https://homigocare-complete-admin.vercel.app/install.html` (`HTTP 200` verified) |
| GitHub Repository | `rajahaider50/HOMIGO-CARE-APPs` (`main`) |
| Patient Android Package | `pk.homigocare.patient` |
| Professional Android Package | `pk.homigocare.professional` |
| Cloudinary Cloud Name | `dv3auxvfg` |
| Verified Admin Accounts | `admin@gmail.com` (enabled), `admin@homigocare.pk` (`{ "role": "admin" }`) |

---

## Core Execution Rule (Connectors First -> Chrome Browser Fallback)

1. **Try Official Connectors / CLI First** (Firebase, Vercel, GitHub, Cloudinary, EmailJS).
2. **Automatic Fallback on 403 / Permission Errors:** Whenever a connector or CLI fails with `403` or missing scope, switch to **Manus's Chrome browser** where owner accounts are signed in:
   - **Firebase Console:** `aunabbas42201@gmail.com` -> `gen-lang-client-0790075532`
   - **Vercel & GitHub:** `rajahaider50` -> Repo `rajahaider50/HOMIGO-CARE-APPs` / Project `homigocare-complete-admin`

---

## Execution Steps & Pending Verifications

### Step 1 — Vercel Environment Variables & Protection ([`./Vercel/README.md`](./Vercel/README.md))
- Keep Deployment Protection non-blocking for `/api/*` and `/install.html` while keeping Admin routes authenticated.
- Confirm server & client (`VITE_FIREBASE_*`) env variable **names** match [`./Vercel/README.md`](./Vercel/README.md), pointing to `FIREBASE_DATABASE_ID=ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` and `FIREBASE_DATABASE_URL=https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`.

### Step 2 — Firebase Console Setup ([`./Firebase/README.md`](./Firebase/README.md))
- Auth providers (`Email/Password`, `Google`) and authorized domain (`homigocare-complete-admin.vercel.app`) are verified active.
- Firestore rules & indexes (`firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`) and RTDB rules (`firebase/database.rules.json`) are deployed.
- Ensure debug & release SHA-1/SHA-256 fingerprints are registered for `pk.homigocare.patient` and `pk.homigocare.professional` and fresh `google-services.json` files (containing RTDB `firebase_url` and `oauth_client`) are uploaded to GitHub Secrets.

### Step 3 — GitHub Actions Variables, Secrets & APK Build ([`./Android/README.md`](./Android/README.md))
- Confirm GitHub Actions Repository Variables on `rajahaider50/HOMIGO-CARE-APPs`:
  - `HOMIGO_API_BASE_URL` = `https://homigocare-complete-admin.vercel.app/api`
  - `HOMIGO_FIRESTORE_DATABASE_ID` = `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`
  - `HOMIGO_FIREBASE_DATABASE_URL` = `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`
- Confirm `PATIENT_GOOGLE_SERVICES_JSON_B64` and `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64` secrets and run **Actions -> Build Homigo Care APKs**.

### Step 4 — Live Smoke Verification (**PENDING** Items)
The following end-to-end checks must be executed with live credentials and remain **PENDING** until verified:
1. **PENDING:** Authenticated Admin login & authenticated `GET /api/health` check on `https://homigocare-complete-admin.vercel.app`.
2. **PENDING:** Authenticated Firestore read/write smoke test against `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`.
3. **PENDING:** Authenticated RTDB `presence/{uid}` & `liveActivity` smoke test at `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`.
4. **PENDING:** Cloudinary live server-signed upload (`POST /api/upload/sign`) & authenticated retrieval test.
5. **PENDING:** EmailJS live test email send from **Admin -> Integrations**.
6. **PENDING:** GitHub Actions APK workflow run (`Build Homigo Care APKs`) on `rajahaider50/HOMIGO-CARE-APPs`.
7. **PENDING:** Manual confirmation of GitHub Actions repository variables (`HOMIGO_API_BASE_URL`, `HOMIGO_FIRESTORE_DATABASE_ID`, `HOMIGO_FIREBASE_DATABASE_URL`).
