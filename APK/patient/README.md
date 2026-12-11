# Patient App APK Output (`APK/patient/`)

**APK filename:** `HomigoCare-Patient.apk` (`pk.homigocare.patient`)

The Homigo Care Patient App is built with pure **Kotlin + Jetpack Compose** (`:android_patient` + `:android_core`).

## Generated Locally via Gradle
```bash
./gradlew :android_patient:assembleDebug
cp android-patient/build/outputs/apk/debug/android_patient-debug.apk APK/patient/HomigoCare-Patient.apk
```

For signed release builds (locally or via GitHub Actions `.github/workflows/build-apk.yml`):
- Add `android-patient/google-services.json` (or `PATIENT_GOOGLE_SERVICES_JSON_B64` secret in GitHub Actions) for live Firebase Auth / Firestore / Google Sign-In.
- Run `./gradlew :android_patient:assembleRelease`.
