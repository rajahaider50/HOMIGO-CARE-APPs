# Firebase Setup Guide for Manus AI

- **Firebase Project ID:** `gen-lang-client-0790075532`
- **Owner Google Account (Chrome Browser):** `aunabbas42201@gmail.com`
- **Selected Free-Tier Firestore Database:** `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (`freeTier: true`)
- **Firestore Region:** `asia-south1`
- **Realtime Database URL:** `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`
- **Android App Packages:** `pk.homigocare.patient`, `pk.homigocare.professional`
- **Plan Constraint:** Firebase **Spark / No-Cost Free Plan ONLY** (never enable Blaze or billing; no Firebase Cloud Functions; no Firebase Storage — Cloudinary handles all uploads).

> **Important:** Project `gen-lang-client-0790075532` previously had older `freeTier: false` databases (`ai-studio-android-homigoca-24b3df66-dda1-4227-8dd0-2416c1259fb7` and `ai-studio-android-homigoca-7bf03142-f9ce-49fe-9bbf-4edb71dbafcb`). Always target **`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`** and deploy rules/indexes explicitly using `firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`.

---

## 1. Authentication Providers & Admin Accounts (Verified)

- **Email/Password** provider: Enabled.
- **Google** provider: Enabled.
- **Authorized domain added:** `homigocare-complete-admin.vercel.app` (alongside `localhost` / Firebase hosting defaults).
- **Admin accounts verified in Auth:**
  - `admin@gmail.com` (exists & enabled; `POST /api/admin/ensure-session` assigns `{ "role": "admin" }` on sign-in when listed in `ADMIN_EMAIL` / `ADMIN_EMAILS`).
  - `admin@homigocare.pk` (exists, enabled, and has custom claim `{ "role": "admin" }`).
- **Security rule:** Never place `ADMIN_PASSWORD` or service-account JSON in Git. Store passwords and service-account credentials only in Vercel Environment Variables.

---

## 2. Firestore Rules & Composite Indexes (`freeTier: true` Target)

Rules (`/firebase/firestore.rules`) and composite indexes (`/firebase/firestore.indexes.json`) have been deployed using the explicit named target:

```bash
firebase deploy --only firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e
```

If updating rules later via Firebase Console (`aunabbas42201@gmail.com` -> **Build -> Firestore Database**):
1. Select **`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`** in the database dropdown (not `(default)` or any `freeTier: false` database).
2. Paste `/firebase/firestore.rules` into **Rules** and publish.
3. Verify **Indexes -> Composite** matches `/firebase/firestore.indexes.json` (`appointments`, `professionals`, `notifications`, `reviews`).
4. **Live smoke test:** **PENDING** (run authenticated read/write verification on `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`).

---

## 3. Realtime Database (Spark Free) & Protected Rules

- **Instance URL:** `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`
- **Rules Source:** `/firebase/database.rules.json` (already deployed).
- **Expected Security Behavior (DO NOT CHANGE TO PUBLIC):**
  - Root `.read` and `.write` are intentionally `false`. Unauthenticated requests to `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app/.json` returning `HTTP 401 Permission denied` confirm protection is active.
  - `presence`: readable by authenticated users (`auth != null`); writable only by the matching user (`auth.uid === $uid`) or an admin (`auth.token.role === 'admin'`).
  - `liveActivity`: readable only by admins (`auth.token.role === 'admin'`); appendable by authenticated users (`auth != null && !data.exists() && newData.hasChildren(['text', 'type', 'at'])`).
- **Live authenticated smoke test:** **PENDING** (verify authenticated `presence/{uid}` and admin `liveActivity` read/write).

---

## 4. Android SHA-1 / SHA-256 & `google-services.json`

1. Ensure SHA-1 & SHA-256 fingerprints from your Android signing keystores are registered on both Firebase Android apps:
   - `pk.homigocare.patient`
   - `pk.homigocare.professional`
2. Download fresh `google-services.json` files from **Project Settings -> Your apps** and confirm each includes:
   - `"firebase_url": "https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app"` under `project_info`
   - Non-empty `"oauth_client"` entries for Google Sign-In
3. Never commit `google-services.json` to Git; base64-encode into GitHub Actions Secrets per [`../Android/README.md`](../Android/README.md).
