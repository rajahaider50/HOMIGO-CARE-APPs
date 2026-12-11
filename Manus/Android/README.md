# Android APK Builds & Mobile Auth Guide for Manus AI

- **GitHub Repository:** `rajahaider50/complete-Apps`
- **Workflow File:** `.github/workflows/build-apk.yml` (**Build Homigo Care APKs**)
- **Patient Package:** `pk.homigocare.patient`
- **Professional Package:** `pk.homigocare.professional`
- **Flutter SDK Note:** This container does not include the Flutter SDK; all release APK compilation runs cleanly in GitHub Actions CI or a local machine with Flutter `>=3.24.0`.

> **Browser Fallback Rule:** The GitHub API connector previously returned `HTTP 403` when attempting to write GitHub Actions Secrets. **Open Manus's Chrome browser (`rajahaider50`)** on `https://github.com/rajahaider50/complete-Apps/settings/secrets/actions` and add the secrets & variables below directly via browser UI.

---

## 1. Required GitHub Actions Secrets

Encode both freshly downloaded `google-services.json` files (downloaded *after* enabling RTDB and adding SHA-1/SHA-256 in [`../Firebase/README.md`](../Firebase/README.md)) to single-line Base64 without newlines:

```bash
# macOS / Linux:
base64 -w 0 patient/android/app/google-services.json
base64 -w 0 professional/android/app/google-services.json
```

Add these two **Repository Secrets** in GitHub -> Settings -> Secrets and variables -> Actions -> **Secrets**:
- `PATIENT_GOOGLE_SERVICES_JSON_B64`
- `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64`

---

## 2. Required GitHub Actions Repository Variables

Add these under **Settings -> Secrets and variables -> Actions -> Variables**:

| Variable Name | Value |
| --- | --- |
| `HOMIGO_API_BASE_URL` | `https://homigocare-complete-admin-rajahaider50.vercel.app/api` |
| `HOMIGO_FIRESTORE_DATABASE_ID` | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` (Firebase-reported `freeTier: true`) |
| `HOMIGO_FIREBASE_DATABASE_URL` | Your RTDB URL from [`../Firebase/README.md`](../Firebase/README.md) (recommended once RTDB is created) |

*(Default fallbacks exist inside `AppConfig` and `.github/workflows/build-apk.yml` for the API URL and Firestore Database ID. The repository variable may override the fallback; GitHub variable access currently returns 403, so manually confirm/update `HOMIGO_FIRESTORE_DATABASE_ID` in the repository UI.)*

---

## 3. Run the APK Workflow

1. Open **Actions -> Build Homigo Care APKs -> Run workflow (`main`)**.
2. Confirm these steps pass cleanly for both `patient` and `professional`:
   - `flutter gen-l10n` (inside `shared/homigo_core`)
   - `flutter analyze` & `flutter test`
   - `flutter build apk --release` with `--dart-define` values
3. Download artifacts:
   - `HomigoCare-Patient-APK`
   - `HomigoCare-Professional-APK`

---

## 4. Built-In Mobile Stability, Multi-Auth & Console Verification

Both apps now include:
- **Zero silent crash-to-close:** `runZonedGuarded`, `FlutterError.onError`, `PlatformDispatcher.instance.onError`, custom `ErrorWidget.builder`, and `HomigoCrashScreen` display a full-screen copyable error view on startup/runtime crashes.
- **Nullable RTDB resilience:** App startup succeeds even if `firebase_url` / RTDB is temporarily missing.
- **Collapsible / Hideable In-App Console:** Floating pill (can be completely hidden) + **Profile -> Settings -> Open Console** button with **Copy All**, **Clear**, and level filters (`All` / `Error` / `Network` / `Info`).
- **4 Sign-In Options on Login Screen:**
  1. **WhatsApp OTP** (`03XX-XXXXXXX`, Demo Mode `123456` or live server)
  2. **Email & Password** (Sign In, Sign Up, Forgot Password reset email)
  3. **Continue with Google** (`google_sign_in`, synced via `POST /api/auth/session-role`)
  4. **SMS OTP** ("Coming Soon" card/dialog so users clearly understand SMS OTP is planned next)
