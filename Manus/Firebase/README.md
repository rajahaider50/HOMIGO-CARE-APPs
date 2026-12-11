# Firebase Setup Guide for Manus AI

- **Firebase Project ID:** `gen-lang-client-0790075532`
- **Owner Google Account (Chrome Browser):** `aunabbas42201@gmail.com`
- **Selected Firestore Database:** `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (`freeTier: true` reported by Firebase)
- **Firestore Region:** `asia-south1`
- **Android App Packages:** `pk.homigocare.patient`, `pk.homigocare.professional`
- **Plan Constraint:** Firebase **Spark Free Plan only**. Billing/Blaze must remain disabled; no Cloud Functions and no Firebase Storage. Cloudinary handles uploads.

> **Browser Fallback Rule:** Earlier CLI deploys returned `HTTP 403` because project billing is disabled. Do **NOT** enable paid billing. Use **Manus's logged-in Chrome browser** (`aunabbas42201@gmail.com`) at `https://console.firebase.google.com/project/gen-lang-client-0790075532` to complete every step below directly in Firebase Console.

---

## 1. Enable Authentication Providers & Verify Admin Account

1. Open **Build -> Authentication -> Sign-in method**.
2. Enable **Email/Password** (leave Email link optional).
3. Enable **Google**:
   - Set support email to `aunabbas42201@gmail.com`.
   - Save and copy the **Web client ID** (`...apps.googleusercontent.com`) if needed for reference.
4. Open **Authentication -> Settings -> Authorized domains** and verify these domains are present:
   - `localhost`
   - `homigocare-complete-admin-rajahaider50.vercel.app`
   - Any active `.vercel.app` preview/production alias in use.
5. Open **Authentication -> Users** and confirm `admin@gmail.com` exists and is **Enabled**.
   - **Important:** Do **not** hardcode passwords in git or prompt files. Ensure `ADMIN_EMAIL=admin@gmail.com` and the matching `ADMIN_PASSWORD` live only in Vercel Environment Variables.
   - When `admin@gmail.com` signs into `/admin/login`, the API endpoint `POST /api/admin/ensure-session` automatically grants `{ role: 'admin' }` custom claims and creates all default Firestore collections/settings.

---

## 2. Publish Firestore Rules & Composite Indexes (Named Database)

1. Open **Build -> Firestore Database** in Chrome.
2. In the database selector dropdown at the top, select:
   `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (the Firebase-reported free-tier database). Do **not** delete any other database or enable billing.
   - The repository now targets this ID by default, but live rules/index acceptance still requires verification in Firebase Console.
3. Open the **Rules** tab:
   - Copy the full contents of `/firebase/firestore.rules` (which is kept identical to `/firestore.rules`).
   - Paste into the Firebase Console Rules editor and click **Publish**.
4. Open the **Indexes -> Composite** tab:
   - Ensure every composite index listed in `/firebase/firestore.indexes.json` exists (`professionals`, `appointments`, `notifications`, `reviews`, `auditLogs`). Create any missing index via the Console UI or run `firebase deploy --only firestore:indexes` if CLI succeeds after login.

---

## 3. Create Realtime Database (Spark Free) & Publish Rules

Patient/Professional presence indicators and the Admin Live Activity Ticker use Realtime Database (RTDB). Mobile apps safely degrade when RTDB URL is absent, so enabling RTDB unlocks live presence:

1. Open **Build -> Realtime Database**.
2. If not yet created, click **Create Database**, choose **Singapore (`asia-southeast1`)** (or `us-central1` on Spark), and **Start in locked mode**.
3. Copy the resulting RTDB URL (for example `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`).
4. Open **Realtime Database -> Rules**, paste `/firebase/database.rules.json`, and click **Publish**.
5. Save that URL in **two places**:
   - **Vercel** (`homigocare-complete-admin`): `FIREBASE_DATABASE_URL`
   - **GitHub Repository Variables** (`rajahaider50/complete-Apps`): `HOMIGO_FIREBASE_DATABASE_URL`

---

## 4. Register Android SHA-1 / SHA-256 & Download Fresh `google-services.json`

Google Sign-In (`google_sign_in`) requires SHA-1 fingerprints registered in Firebase:

1. Generate fingerprints from the keystore used by GitHub Actions / local Gradle builds (e.g. Android debug keystore or release keystore):
   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
   *(For CI release APKs, inspect whichever keystore `.github/workflows/build-apk.yml` signs with, and add both SHA-1 & SHA-256.)*
2. Open **Project Settings -> Your apps** in Firebase Console:
   - Select **`pk.homigocare.patient`** -> Add Fingerprint (SHA-1 & SHA-256).
   - Select **`pk.homigocare.professional`** -> Add Fingerprint (SHA-1 & SHA-256).
3. **After** enabling RTDB and adding fingerprints, download fresh **`google-services.json`** for both apps. Verify each downloaded file contains:
   - `"firebase_url"` (under `project_info`)
   - Non-empty `"oauth_client"` entries (required for Google Sign-In)
4. Do **NOT** commit `google-services.json` to git. Follow [`../Android/README.md`](../Android/README.md) to base64-encode both files into GitHub Actions Secrets.
