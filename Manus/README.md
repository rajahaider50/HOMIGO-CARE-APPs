# HOMIGO CARE — Master Operations & Integration Guide for Manus AI

This folder is the **single operational playbook for Manus AI** to finish wiring every live cloud service, permission, database rule, Vercel variable, and Android APK secret for **HOMIGO CARE**.

---

## Core Execution Rule (Connectors First -> Chrome Browser Fallback)

1. **Try Official Connectors / CLI First** (Firebase, Vercel, GitHub, Cloudinary, EmailJS).
2. **Automatic Fallback on 403 / Permission / Billing Errors:** Whenever a connector or CLI fails with `403`, missing scope, billing restriction, or interactive login requirements, **immediately switch to Manus's built-in Chrome browser** where the project owner's accounts are already signed in:
   - **Firebase Console:** `aunabbas42201@gmail.com` -> Project `gen-lang-client-0790075532`
   - **Vercel & GitHub:** `rajahaider50` -> Repo `rajahaider50/complete-Apps` / Project `homigocare-complete-admin`
3. **Security Rule (Zero Literal Passwords in Git):** Never commit `ADMIN_PASSWORD`, `google-services.json`, service account private keys, Cloudinary secrets, or EmailJS private keys into the repository or Markdown files. Store all secrets only in **Vercel Environment Variables**, **GitHub Actions Secrets**, or Admin Panel **Settings -> Integrations (`secrets/*`)**.

---

## Live Project Identifiers

| Component | Value |
| --- | --- |
| Firebase Project ID | `gen-lang-client-0790075532` |
| Selected Firestore Database ID | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (`freeTier: true` reported by Firebase) |
| Firestore Region | `asia-south1` |
| Vercel Project | `homigocare-complete-admin` (Root dir: `admin`) |
| Production API Base URL | `https://homigocare-complete-admin-rajahaider50.vercel.app/api` |
| GitHub Repository | `rajahaider50/complete-Apps` (`main`) |
| Patient Android Package | `pk.homigocare.patient` |
| Professional Android Package | `pk.homigocare.professional` |
| Cloudinary Cloud Name | `dv3auxvfg` |
| Primary Admin Email | `admin@gmail.com` (user already created in Firebase Auth) |

---

## Exact Execution Order (Do Steps 1 -> 6 in Sequence)

### Step 1 — Vercel Deployment Protection & Environment Variables
Follow [`./Vercel/README.md`](./Vercel/README.md):
- In **Chrome -> Vercel Dashboard -> `homigocare-complete-admin` -> Settings -> Deployment Protection**, **disable Vercel Authentication / SSO Protection** on Production so mobile APKs receive JSON instead of a `401` Vercel SSO HTML page.
- Verify all server & client (`VITE_FIREBASE_*`) environment variables exist, including `ADMIN_EMAIL=admin@gmail.com`, `ADMIN_PASSWORD` (enter user's private password only inside Vercel), `FIREBASE_DATABASE_ID`, `FIREBASE_DATABASE_URL`, `OTP_SALT`, `BOOTSTRAP_SECRET`, Cloudinary, EmailJS, and WhatsApp (`WHATSAPP_TOKEN`) variables.
- Trigger a Vercel redeploy if any variable changed.

### Step 2 — Firebase Console Setup (Auth, Firestore Rules/Indexes, Spark RTDB, SHA-1)
Follow [`./Firebase/README.md`](./Firebase/README.md):
- Enable **Email/Password** and **Google** sign-in providers in Authentication -> Sign-in method.
- Confirm `admin@gmail.com` is enabled in Authentication -> Users.
- Deploy `firebase/firestore.rules` and `firebase/firestore.indexes.json` to selected database `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (use Firebase Console UI in Chrome if Firebase CLI returns `403`); live acceptance is still pending verification.
- Enable **Realtime Database** (Spark Free Plan) and publish `firebase/database.rules.json`; copy the generated `https://...firebaseio.com` URL into Vercel `FIREBASE_DATABASE_URL` and GitHub Variable `HOMIGO_FIREBASE_DATABASE_URL`.
- Add debug & release **SHA-1 / SHA-256** fingerprints for `pk.homigocare.patient` and `pk.homigocare.professional`, then re-download both `google-services.json` files.

**Free-plan guardrail:** Keep Firebase billing disabled. Do not add Firebase Storage or Cloud Functions; Cloudinary is the upload provider.

### Step 3 — Admin First Login & Auto-Initialization
- Open `https://homigocare-complete-admin-rajahaider50.vercel.app/admin/login` in Chrome.
- Sign in with `admin@gmail.com` and the password configured in Firebase Auth.
- The backend `POST /api/admin/ensure-session` route automatically assigns `{ role: "admin" }` custom claims and idempotently creates `admins/{uid}`, `settings/app`, `settings/integrations`, `config/cities`, `config/specialties`, and `counters/stats`.
- Open **Integrations** in the Admin sidebar -> verify all green checks (Firebase Auth, Firestore, RTDB, Cloudinary, EmailJS) and optionally click **Initialize System / Load demo data**.

### Step 4 — Cloudinary, EmailJS & WhatsApp Verification
- [`./Cloudinary/README.md`](./Cloudinary/README.md): Verify `/api/health` reports Cloudinary `connected` without uploading test files into git.
- [`./EmailJs/README.md`](./EmailJs/README.md): Confirm **Allow EmailJS API for non-browser applications** is enabled and test sending an email from Admin -> Integrations.
- [`./WhatsApp/README.md`](./WhatsApp/README.md): Confirm Bot-Keep API key (when supplied by user) and keep Demo Mode (`123456`) active for pitch/QA fallback.

### Step 5 — GitHub Secrets & Release APK Build
Follow [`./Android/README.md`](./Android/README.md):
- In **Chrome -> GitHub -> `rajahaider50/complete-Apps` -> Settings -> Secrets and variables -> Actions**:
  - Set secrets `PATIENT_GOOGLE_SERVICES_JSON_B64` and `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64` from the freshly downloaded `google-services.json` files (which now include RTDB `firebase_url` + Google OAuth clients).
  - Set repository variables `HOMIGO_API_BASE_URL`, `HOMIGO_FIRESTORE_DATABASE_ID`, and `HOMIGO_FIREBASE_DATABASE_URL`.
- Run **Actions -> Build Homigo Care APKs** and download both APK artifacts.

### Step 6 — End-to-End Smoke Verification
- Test **Admin Web**: login as `admin@gmail.com`, verify Console drawer opens/copies/hides cleanly, no SSO errors in Console.
- Test **Patient & Professional APKs**: test WhatsApp OTP, Email/Password sign-up/login, Google Sign-In, SMS OTP "Coming Soon" dialog, and Profile -> Open Console.
