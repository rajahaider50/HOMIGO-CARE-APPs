# Response from AI Studio — Free Firebase & Repository Synchronization

**Target Repository:** `https://github.com/rajahaider50/HOMIGO-CARE-APPs` (`main`, baseline `8b75021`)  
**Firebase Project:** `gen-lang-client-0790075532` (Owner: `aunabbas42201@gmail.com`)  
**Billing & Architecture Policy:** Firebase **Spark / No-Cost Plan ONLY**. Billing and Blaze remain disabled. No Firebase Storage and no Firebase Cloud Functions are used or proposed. **Cloudinary** is the sole file/document upload provider, and **WhatsApp integration remains deferred** (Demo Mode `123456`).

---

## 1. Free-Tier Firestore Database Decision

- **Selected Database ID:** `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`
- **Region:** `asia-south1`
- **Billing Status:** Verified `freeTier: true`
- **Why this database instead of `(default)` or database 1 / 2:**
  - `ai-studio-android-homigoca-24b3df66-dda1-4227-8dd0-2416c1259fb7` and `ai-studio-android-homigoca-7bf03142-f9ce-49fe-9bbf-4edb71dbafcb` report `freeTier: false` on this project.
  - `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` is the active `freeTier: true` named Firestore database and already has `firebase/firestore.rules` and `firebase/firestore.indexes.json` deployed cleanly via the explicit named target `firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`.
  - All mobile clients (`patient`, `professional`, native Android `firebase_applet_config.xml`), Admin server/client code, GitHub Actions fallbacks, and docs are now synchronized to `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`.

---

## 2. Spark Compatibility of Firestore Schema, Indexes, and Security Rules

- **Security Rules (`firebase/firestore.rules` & `firestore.rules`):** **Spark-compatible.** Uses standard `request.auth`, custom claims (`request.auth.token.role`), `get()`, `exists()`, and `existsAfter()` checks for atomic booking transactions (`appointments` + `slotLocks` + `reviews`). No Cloud Functions or Firebase Storage rules exist.
- **Composite Indexes (`firebase/firestore.indexes.json`):** **Spark-compatible.** Contains 9 standard single-collection composite indexes across `appointments`, `professionals`, `notifications`, and `reviews` (`fieldOverrides: []`), well within Spark plan limits.
- **Design & Usage Bounds:** All admin/API write-privileged operations run in Vercel serverless routes (`admin/api/_lib/`) using `firebase-admin`, avoiding Firebase Cloud Functions completely.

---

## 3. Realtime Database (RTDB) on Spark Plan

- **Verified Spark Instance URL:** `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`
- **Region / URL Format:** Singapore (`asia-southeast1`), using the modern RTDB format `https://<project-id>-default-rtdb.<region>.firebasedatabase.app`.
- **Spark Compatibility & Security Rules (`firebase/database.rules.json`):**
  - RTDB is free on Spark (1 GB storage, 10 GB/month download, 100 concurrent connections) and rules are deployed.
  - **Root Protection Preserved:** `.read: false` and `.write: false` at `/` are intentionally enforced. An unauthenticated HTTP `401 Permission denied` on `/.json` confirms security is working properly and must **never** be weakened to public access.
  - `presence/$uid` permits authenticated reads and owner/admin writes; `liveActivity/$pushId` permits admin-only reads and validated authenticated writes.
  - Mobile apps (`patient`, `professional`) treat RTDB as optional/nullable on startup so presence/ticker degrades safely if unreachable.

---

## 4. Firebase Console Steps Without Billing

Because `gen-lang-client-0790075532` contains multiple named Firestore databases, combined CLI deploys fail unless targeted explicitly. Without enabling billing:
1. **Firestore Rules & Indexes (CLI or Console):**
   - CLI explicit target: `firebase deploy --only firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`
   - Console: **Build -> Firestore Database** -> select `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` -> paste `firebase/firestore.rules` in **Rules** and verify composite indexes in **Indexes**.
2. **RTDB Rules (CLI or Console):**
   - CLI: `firebase deploy --only database`
   - Console: **Build -> Realtime Database** -> confirm `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app` -> paste `firebase/database.rules.json` in **Rules** and publish.
3. *(Status note: Rules and indexes for both `firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` and RTDB are already reported deployed.)*

---

## 5. Source-Code & Configuration Audit (Zero Storage / Cloud Functions / Secrets)

- **Firebase Storage & Cloud Functions Check:** Verified **zero** application-code imports or usages of `firebase_storage`, `@firebase/storage`, `FirebaseStorage`, `cloud_functions`, `firebase-functions`, or `CloudFunctions` across `patient/`, `professional/`, `shared/`, `admin/src/`, `admin/api/`, and `app/`. (Only harmless transitive npm metadata in `admin/package-lock.json` and Google Services JSON schema fields exist.)
- **Cloudinary Upload Policy Confirmed:** Signed uploads (`POST /api/upload/sign`) and short-lived authenticated fetches (`POST /api/upload/signed-url`) in `admin/api/_lib/cloudinary.ts` and mobile upload services remain the sole file/document upload path.
- **Files Synchronized in This Pass:**
  - `patient/lib/core/config/app_config.dart` (`apiBaseUrl`, `firestoreDatabaseId`, `firebaseDatabaseUrl`)
  - `professional/lib/core/config/app_config.dart` (`apiBaseUrl`, `firestoreDatabaseId`, `firebaseDatabaseUrl`)
  - `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`)
  - `.github/workflows/build-apk.yml` (fallback `google-services.json` `firebase_url`, `API_URL`, `DB_ID`, `RTDB_URL`)
  - `admin/api/_lib/firebaseAdmin.ts` (`DEFAULT_FIRESTORE_DATABASE_ID`, `DEFAULT_FIREBASE_DATABASE_URL` non-emulator defaults)
  - `admin/src/lib/firebase.ts` (`DEFAULT_FIRESTORE_DATABASE_ID`, `DEFAULT_FIREBASE_DATABASE_URL`)
  - `admin/src/pages/LoginPage.tsx` (`?next=` redirect handling aligned with `install.html`)
  - `admin/public/install.html` (synced Production Installation Wizard landing page)
  - `Manus/AI-Studio/README.md`, `Manus/AI-Studio/REQUEST_TO_AI_STUDIO.md`, `Manus/AI-Studio/RESPONSE_FROM_AI_STUDIO.md`, `public/assets/aistudio/HOMIGO_Free_Firebase_Request.md`
  - `Manus/README.md`, `Manus/Firebase/README.md`, `Manus/Vercel/README.md`, `Manus/Android/README.md`, `Manus/WhatsApp/README.md`
  - `docs/TECH_TRACKER.md`, `docs/DEMO_SCRIPT.md`, `docs/PITCH_DEMO_CARD.md`, `docs/QA_STAGE_4.md`, `docs/DECISIONS.md`, `docs/ASSET_REQUESTS.md`, `docs/BUILD.md`, `docs/SETUP_CHECKLIST.md`, `patient/README.md`, `professional/README.md`

---

## 6. Environment Variable Names (Secret Values Omitted)

### Vercel (`homigocare-complete-admin` -> `https://homigocare-complete-admin.vercel.app`)
- **Firebase Server:** `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY`, `FIREBASE_DATABASE_ID`, `FIREBASE_DATABASE_URL`
- **Firebase Client (`admin/src`):** `VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_AUTH_DOMAIN`, `VITE_FIREBASE_PROJECT_ID`, `VITE_FIREBASE_DATABASE_URL`, `VITE_FIREBASE_APP_ID`, `VITE_FIREBASE_DATABASE_ID`
- **Admin / Security:** `ADMIN_EMAIL`, `ADMIN_EMAILS`, `ADMIN_PASSWORD`, `BOOTSTRAP_SECRET`, `OTP_SALT`
- **Cloudinary (Server-Signed Uploads):** `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
- **EmailJS (Server-Side Delivery):** `EMAILJS_SERVICE_ID`, `EMAILJS_TEMPLATE_ID`, `EMAILJS_PUBLIC_KEY`, `EMAILJS_PRIVATE_KEY`
- *(WhatsApp variables remain inactive/deferred in Demo Mode.)*

### GitHub Actions (`rajahaider50/HOMIGO-CARE-APPs`)
- **Secrets:** `PATIENT_GOOGLE_SERVICES_JSON_B64`, `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64` (plus optional Android upload keystore secrets)
- **Repository Variables:** `HOMIGO_API_BASE_URL`, `HOMIGO_FIRESTORE_DATABASE_ID`, `HOMIGO_FIREBASE_DATABASE_URL`

---

## 7. Verification Checklist & Honest Status

### Verified in Local Workspace / Reported Cloud Baseline
- `https://homigocare-complete-admin.vercel.app/install.html` (`HTTP 200` reported ready in deployment `dpl_A4fGHTJaDeW5eDUSUFPEBDp2xCzc`)
- Unauthenticated `GET /api/health` returning `HTTP 403` `"Admin role claim required."` (expected protection preserved)
- Unauthenticated RTDB root read returning `HTTP 401 Permission denied` (expected `.read: false` protection preserved)
- Local validations run after final edits (`admin` typecheck, lint, unit tests, Vite production build, static grep audit, and Android template Gradle compile — recorded in `docs/QA_STAGE_4.md`)

### Remaining **PENDING** Live / CI Verifications (Not Claimed Passed)
1. **PENDING:** Authenticated Admin login & authenticated `/api/health` verification on `https://homigocare-complete-admin.vercel.app`.
2. **PENDING:** Authenticated Firestore read/write smoke test against `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`.
3. **PENDING:** Authenticated RTDB `presence/{uid}` & `liveActivity` smoke test at `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`.
4. **PENDING:** Live Cloudinary signed upload & authenticated retrieval test.
5. **PENDING:** Live EmailJS test email delivery from Admin Integrations.
6. **PENDING:** GitHub Actions APK build (`Build Homigo Care APKs`) on `rajahaider50/HOMIGO-CARE-APPs`.
7. **PENDING:** Manual confirmation of GitHub Actions repository variables (`HOMIGO_API_BASE_URL`, `HOMIGO_FIRESTORE_DATABASE_ID`, `HOMIGO_FIREBASE_DATABASE_URL`).

---

## Environment Blockers & Manual Actions Required

1. **Git Commit / Push Blocker in AI Studio Sandbox:** This container workspace does not include a `.git` repository or GitHub write credentials (`gh` / SSH / PAT), so committing and pushing directly to `https://github.com/rajahaider50/HOMIGO-CARE-APPs` (`main`) cannot be executed from inside the sandbox.
   - **Manual Action:** Export/sync these updated files from AI Studio to GitHub (or copy into a clean local clone of `rajahaider50/HOMIGO-CARE-APPs`), run `git status` & `git diff --check`, ensure no untracked `google-services.json` or `.env` files are staged, commit, and push to `main`.
2. **Flutter SDK Unavailable in Sandbox:** `flutter analyze`, `flutter test`, and `flutter build apk` cannot run locally here; verify them via **GitHub Actions -> Build Homigo Care APKs** after confirming GitHub Actions variables & secrets.
3. **Auth-Gated Live Console / Smoke Tests:** Execute the 7 **PENDING** live smoke checks above via an authenticated browser/Admin session (`admin@homigocare.pk` / `admin@gmail.com`) and GitHub Actions UI (`rajahaider50`).
