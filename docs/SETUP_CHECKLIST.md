# HOMIGO CARE — Owner Setup Checklist

This checklist lists every manual click required in external dashboards (Firebase, Cloudinary, EmailJS, Vercel, WhatsApp). No paid plans are required—everything uses free tiers.

---

## 1. Firebase (Spark / Free Plan)

1. Go to [Firebase Console](https://console.firebase.google.com/) and click **Create a project**.
   - Project name: `homigo-care` (or your preferred name).
   - Disable Google Analytics if you want faster setup, or keep it enabled (free).
2. **Add Android App 1 (Patient App):**
   - Click **Add app** -> **Android**.
   - Android package name: `pk.homigocare.patient` (exact).
   - App nickname: `Homigo Care`.
   - Click **Register app**, download `google-services.json`, and place it at `patient/android/app/google-services.json` (never commit to Git).
3. **Add Android App 2 (Professional App):**
   - Click **Add app** -> **Android**.
   - Android package name: `pk.homigocare.professional` (exact).
   - App nickname: `Homigo Care Pro`.
   - Click **Register app**, download `google-services.json`, and place it at `professional/android/app/google-services.json` (never commit to Git).
4. **Add Web App (Admin Panel):**
   - Click **Add app** -> **Web** (`</>`).
   - App nickname: `Homigo Care Admin`.
   - Copy the `firebaseConfig` values (`apiKey`, `authDomain`, `projectId`, `appId`, `databaseURL`) into Vercel environment variables (`VITE_FIREBASE_*`).
5. **Enable Cloud Firestore:**
   - Left menu -> **Build** -> **Firestore Database** -> **Create database**.
   - Select **Start in production mode**.
   - Location: **`asia-south1` (Mumbai)** (or your preferred region).
   - After creation, go to **Firestore Database** -> **Time-to-live (TTL)** -> **Create policy**:
     - Collection group: `otpSessions`
     - Timestamp field: `expiresAt`
     - Enable TTL (auto-deletes expired OTP records for free).
6. **Enable Realtime Database:**
   - Left menu -> **Build** -> **Realtime Database** -> **Create Database**.
   - Location: **`asia-southeast1` (Singapore)**.
   - Start in **locked mode** (rules will be deployed via `firebase/database.rules.json` in Stage 1).
7. **Enable Authentication:**
   - Left menu -> **Build** -> **Authentication** -> **Get started**.
   - Under **Sign-in method**, enable **Email/Password** (used for Admin login; Patient/Professional custom tokens work automatically with no extra provider).
8. **Generate Service Account Key (for Vercel API):**
   - Click the gear icon next to **Project Overview** -> **Project settings** -> **Service accounts**.
   - Click **Generate new private key** -> **Generate key** (downloads a `.json` file; never commit to Git).
   - From that JSON file, copy `project_id`, `client_email`, and `private_key` (keeping `\n` escapes) into Vercel environment variables (`FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY`).

---

## 2. Cloudinary (Free Plan)

1. Sign up or log in at [Cloudinary](https://cloudinary.com/).
2. On the **Programmable Media Dashboard**, copy:
   - **Cloud Name** -> `CLOUDINARY_CLOUD_NAME`
   - **API Key** -> `CLOUDINARY_API_KEY`
   - **API Secret** -> `CLOUDINARY_API_SECRET` (never put in mobile apps or Admin front-end; Vercel server-only).
3. Go to **Settings** -> **Security** and verify **Delivery type: Authenticated** is permitted (default on free accounts, used for private CNIC/Licence/Degree demo documents).

---

## 3. EmailJS (Free Plan)

1. Sign up or log in at [EmailJS](https://www.emailjs.com/).
2. **Email Services** -> **Add New Service** -> connect Gmail or your SMTP sender -> copy the **Service ID** (`EMAILJS_SERVICE_ID`).
3. **Email Templates** -> **Create New Template** (create **ONE** generic template to stay within free template limits):
   - Subject: `{{subject}}`
   - Body (HTML or text) using variables:
     - `{{to_name}}`
     - `{{title}}`
     - `{{message}}`
     - `{{cta_text}}`
     - `{{cta_url}}`
   - To Email field: `{{to_email}}`
   - Save and copy **Template ID** (`EMAILJS_TEMPLATE_ID`).
4. **Account** -> **General**: copy **Public Key** (`EMAILJS_PUBLIC_KEY`).
5. **Account** -> **Security**:
   - Copy **Private Key** (`EMAILJS_PRIVATE_KEY` — server-only).
   - **CRITICAL:** Turn ON **"Allow EmailJS API for non-browser applications"** so Vercel serverless functions can send emails.

---

## 4. Vercel (Hobby / Free Plan)

1. Push this repository to `https://github.com/rajahaider50/HOMIGO-CARE-APPs` (`main`; confirm `.gitignore` blocks `.env*` and `google-services.json`).
2. Vercel project: **`homigocare-complete-admin`** (`https://homigocare-complete-admin.vercel.app`, Root Directory: `admin`).
3. Open **Environment Variables** and add every variable listed in `admin/.env.example` (never store real secret values or passwords in Git):
   - `FIREBASE_PROJECT_ID` (`gen-lang-client-0790075532`), `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY`, `FIREBASE_DATABASE_ID` (`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`), `FIREBASE_DATABASE_URL` (`https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`)
   - `VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_AUTH_DOMAIN`, `VITE_FIREBASE_PROJECT_ID`, `VITE_FIREBASE_APP_ID`, `VITE_FIREBASE_DATABASE_ID`, `VITE_FIREBASE_DATABASE_URL`
   - `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
   - `EMAILJS_SERVICE_ID`, `EMAILJS_TEMPLATE_ID`, `EMAILJS_PUBLIC_KEY`, `EMAILJS_PRIVATE_KEY`
   - `OTP_SALT`, `BOOTSTRAP_SECRET` (long random strings)
   - `ADMIN_EMAIL` (`admin@gmail.com`), `ADMIN_EMAILS` (`admin@gmail.com,admin@homigocare.pk`), `ADMIN_PASSWORD` (private password configured in Firebase Auth & Vercel Env only)
4. Click **Deploy** (verify `https://homigocare-complete-admin.vercel.app/install.html` returns HTTP `200`, while unauthenticated `/api/health` returns HTTP `403`).

---

## 5. Post-Deploy & Initialization

1. Deploy Firebase Security Rules & Indexes explicitly targeting the verified `freeTier: true` Firestore database and Spark RTDB:
   ```bash
   firebase login
   firebase use gen-lang-client-0790075532
   firebase deploy --only firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e
   firebase deploy --only database
   ```
   *(Never weaken RTDB root `.read: false` / `.write: false` rules in `firebase/database.rules.json`.)*
2. Open `https://homigocare-complete-admin.vercel.app/install.html` or `/admin/login` and sign in (`admin@homigocare.pk` / `admin@gmail.com`).
3. Go to **Integrations & Setup Wizard (A9)**, click **Initialize System**, optionally click **Load demo data**, and run live authenticated smoke tests (**PENDING** until verified: Admin login & `/api/health`, Firestore read/write, RTDB presence/liveActivity, Cloudinary upload, EmailJS send).

---

## 6. WhatsApp Status (Deferred — Demo Mode Active)

WhatsApp gateway integration remains **deferred** and must **not** be activated during this cycle. Keep **Demo Mode** (`OTP 123456`) active for OTP testing, while using **Email & Password** or **Continue with Google** for live authenticated logins.
