# Native Kotlin & Jetpack Compose Android Builds Guide for Manus AI

- **GitHub Repository:** `rajahaider50/HOMIGO-CARE-APPs` (`main`)
- **Workflow File:** `.github/workflows/build-apk.yml` (**Build Homigo Care Native Android APKs**)
- **Modules:** `:android_core` (`android-core/`), `:android_patient` (`android-patient/`), `:android_professional` (`android-professional/`)
- **Patient Package:** `pk.homigocare.patient`
- **Professional Package:** `pk.homigocare.professional`

---

## 1. Required GitHub Actions Secrets (Firebase `google-services.json`)

Encode the Firebase config files from Firebase Console (with Android SHA-1/SHA-256 and Singapore RTDB `firebase_url`) without newlines:

```bash
base64 -w 0 android-patient/google-services.json
base64 -w 0 android-professional/google-services.json
```

Save them under `rajahaider50/HOMIGO-CARE-APPs -> Settings -> Secrets and variables -> Actions -> Secrets`:
- `PATIENT_GOOGLE_SERVICES_JSON_B64`
- `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64`

---

## 2. Repository Variables (Defaults Pre-Configured in `android-core/build.gradle.kts` & Workflow)

| Variable Name | Value |
| --- | --- |
| `HOMIGO_API_BASE_URL` | `https://homigocare-complete-admin.vercel.app/api` |
| `HOMIGO_FIRESTORE_DATABASE_ID` | `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` |
| `HOMIGO_FIREBASE_DATABASE_URL` | `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app` |

---

## 3. Native Architecture Highlights (Pure Kotlin + Jetpack Compose)
- **Visual Parity:** Uses brand CSS tokens from `admin/src/styles/tokens.css` (`#0D5C6A`, `#26B3BD`, `#F97E4E`), bundled Google Fonts (`Inter`, `Noto Nastaliq Urdu`, `Noto Naskh Arabic`), dynamic EN/UR RTL switching, squircle cards, custom vector avatar medallions, and floating glass bottom navigation.
- **Play Policy Compliance:** Uses zero-permission `ActivityResultContracts.PickVisualMedia` and `Intent.ACTION_DIAL`.
- **Resilience & Diagnostics:** Global crash capture with `HomigoCrashScreen` + collapsible `HomigoConsoleOverlay` (pill + Settings button + Copy All + filters) + safe startup guard if `google-services.json` is not bundled locally.
- **Multi-Auth:** WhatsApp OTP (`Demo Mode 123456`), Email/Password, Credential Manager Google Sign-In (`POST /api/auth/session-role`), and SMS OTP (`Coming Soon`).
