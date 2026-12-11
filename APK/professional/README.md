# Professional App APK Output (`APK/professional/`)

**APK filename:** `HomigoCare-Professional.apk` (`pk.homigocare.professional`)

The Homigo Care Professional App is built with pure **Kotlin + Jetpack Compose** (`:android_professional` + `:android_core`).

## Generated Locally via Gradle
```bash
./gradlew :android_professional:assembleDebug
cp android-professional/build/outputs/apk/debug/android_professional-debug.apk APK/professional/HomigoCare-Professional.apk
```

For signed release builds (locally or via GitHub Actions `.github/workflows/build-apk.yml`):
- Add `android-professional/google-services.json` (or `PROFESSIONAL_GOOGLE_SERVICES_JSON_B64` secret in GitHub Actions) for live Firebase Auth / Firestore / Google Sign-In.
- Run `./gradlew :android_professional:assembleRelease`.
