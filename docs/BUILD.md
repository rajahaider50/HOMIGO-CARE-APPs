# HOMIGO CARE — Native Kotlin & Jetpack Compose APK Build Guide

Both **HOMIGO CARE Patient** (`pk.homigocare.patient`) and **HOMIGO CARE Professional** (`pk.homigocare.professional`) now run natively on **Kotlin + Jetpack Compose + Material 3**, sharing `:android_core` and talking directly to the existing **Firebase Spark** project (`gen-lang-client-0790075532`), free-tier **Firestore** (`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`), **Singapore RTDB**, and **Vercel Serverless API** (`https://homigocare-complete-admin.vercel.app/api`).

---

## Option A — Local Gradle Build (Produces Installable APKs Directly)

### Prerequisites
- JDK 17+ / 21 and Android SDK (`compileSdk 36`, `minSdk 24`).
- For live Firebase Auth & Firestore on real devices, place your Firebase config files in:
  - `android-patient/google-services.json` (`pk.homigocare.patient`)
  - `android-professional/google-services.json` (`pk.homigocare.professional`)

*(Note: Debug builds still compile safely even without `google-services.json` on disk; when missing, both apps display a clean configuration notice instead of crashing.)*

### Run unit tests & build APKs
```bash
./gradlew :android_core:testDebugUnitTest :android_patient:assembleDebug :android_professional:assembleDebug
```

Generated installable APKs are copied to:
- `APK/patient/HomigoCare-Patient.apk`
- `APK/professional/HomigoCare-Professional.apk`

For release-signed APKs (using `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` or fallback debug keystore):
```bash
./gradlew :android_patient:assembleRelease :android_professional:assembleRelease
```

---

## Option B — Automated Cloud Build (GitHub Actions)

1. Push to `https://github.com/rajahaider50/HOMIGO-CARE-APPs` (`main`).
2. Confirm GitHub Repository Secrets:
   - `PATIENT_GOOGLE_SERVICES_JSON_B64` (base64 of `android-patient/google-services.json`)
   - `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64` (base64 of `android-professional/google-services.json`)
3. Open **Actions -> Build Homigo Care Native Android APKs -> Run workflow (`main`)**.
4. Download `HomigoCare-Patient-APK` and `HomigoCare-Professional-APK`.
