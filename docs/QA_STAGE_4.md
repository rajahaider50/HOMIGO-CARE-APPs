# HOMIGO CARE — Stage 4 Integration QA Report (`QA-01`)

Date: 2026-12-11
Scope: Full cross-app Stage 4 integration QA (`admin/` + `admin/api/` + `firebase/` + `shared/homigo_core/` + `professional/` + `patient/`).

---

## 1. Automated Verification Executed in Container

| Check | Command | Result | Coverage |
|---|---|---|---|
| **Firebase Rules & Emulator Suite** | `firebase emulators:exec --config firebase/firebase.json --only auth,firestore,database "node --test firebase/rules-tests/rules.test.mjs && npm --prefix admin run test"` | **PASS** (`4/4` rules suites + `11/11` Vitest tests) | `DRAFT->PENDING`, `REJECTED->PENDING`, patient privacy, secrets block, `slotLocks` anti-double-booking, immutable reviews, aggregate rating batch, patient `ACTIVE->DELETED` soft delete, `auditLogs` append-only, Stage 1 E2E, **Stage 4 10-min Pitch Flow E2E**, Admin helpers/API unit suite |
| **Admin TypeScript Typecheck** | `npm --prefix admin run typecheck` | **PASS** (`0` errors) | Both Vite React SPA (`tsconfig.json`) and Vercel serverless API (`tsconfig.api.json`) |
| **Admin ESLint** | `npm --prefix admin run lint` | **PASS** (`0` errors / warnings) | React hooks, refresh, TS strict rules |
| **Admin Production Build** | `npm --prefix admin run build` | **PASS** (`dist/` built cleanly in 10.91s) | Tailwind CSS via PostCSS (0 CDN), bundled `@fontsource/inter` & Noto Urdu fonts, Recharts, TanStack Table |
| **EN / UR i18n Key Parity** | Node key audit script | **PASS** (`286/286` ARB & Dart parity; `267/267` used keys resolved) | `app_en.arb`, `app_ur.arb`, `homigo_strings.dart._en`, `homigo_strings.dart._ur` |
| **Static Code Hygiene** | `grep` scan across `admin/`, `shared/`, `professional/`, `patient/` | **PASS** (`0` TODO/FIXME/lorem, `0` Tailwind CDN, `0` hardcoded `Color(0x` outside `design/`, `0` Material `Icons.`) | Cross-monorepo UI/token compliance |
| **Live Firebase Provisioning & Rules Deploy** | Historical `rpc_action` (`Stage 4`) -> Superseded by explicit Spark `firebase deploy` | **PASS (Aligned)** | Historical Stage 4 RPC initially used `ai-studio-android-homigoca-24b3df66-dda1-4227-8dd0-2416c1259fb7` (`freeTier: false`). Final sync aligned all code, XML, CI fallbacks, and docs to **`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`** (`freeTier: true`, `asia-south1`) and RTDB `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`, where Firestore rules/indexes and protected RTDB rules are deployed |
| **Root Android Wrapper Compile** | `compile_applet` & `./gradlew assembleDebug` | **PASS** | Root Android app compiles cleanly with live `app/google-services.json` + `firebase_applet_config.xml` (Note: `ExampleRobolectricTest` requires network Maven download unavailable in offline sandbox) |

---

## 2. Issues Caught & Fixed During Stage 4 QA & Final Synchronization
1. **Concurrent `runBootstrap` Admin Creation Race (`admin/api/_lib/bootstrap.ts`):** When Vitest ran multiple E2E test suites concurrently against a fresh Auth Emulator, simultaneous `auth.createUser` calls collided with `"The email address is already in use by another account."`. Fixed by making `admin` creation catch concurrent conflicts cleanly and re-fetch via `auth.getUserByEmail`, plus setting `--no-file-parallelism` in `admin/package.json` for Emulator E2E determinism.
2. **Free-Tier Firestore Database & RTDB Alignment (`patient/`, `professional/`, `admin/`, `app/`, `.github/workflows/`):** Historical Stage 4 RPC provisioning created `ai-studio-android-homigoca-24b3df66-dda1-4227-8dd0-2416c1259fb7` (`freeTier: false`). Final repository synchronization aligned `HOMIGO_FIRESTORE_DATABASE_ID` (`AppConfig.firestoreDatabaseId`), `app/src/main/res/values/firebase_applet_config.xml`, `FIREBASE_DATABASE_ID`, `VITE_FIREBASE_DATABASE_ID`, and `.github/workflows/build-apk.yml` to **`ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`** (`freeTier: true`, `asia-south1`), and aligned `firebaseDatabaseUrl` / `FIREBASE_DATABASE_URL` / `VITE_FIREBASE_DATABASE_URL` to **`https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`** alongside canonical production URL **`https://homigocare-complete-admin.vercel.app`**.
3. **Dart Mid-File Import Ordering (`patient/` & `professional/` `app_providers.dart`):** Moved `package:firebase_core/firebase_core.dart` into the top import directives block before static analysis runs in CI.

---

## 3. Pending Live, Auth-Gated & Flutter CI Checks (Not Claimed Verified)
Because the AI Studio cloud container lacks `flutter`, `.git`/GitHub push credentials, and interactive Admin/service-account credentials, the following remain **PENDING**:
1. **PENDING:** Authenticated Admin login & authenticated `/api/health` verification on `https://homigocare-complete-admin.vercel.app`.
2. **PENDING:** Authenticated Firestore read/write smoke test on `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e`.
3. **PENDING:** Authenticated RTDB `presence/{uid}` & `liveActivity` smoke test at `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`.
4. **PENDING:** Cloudinary live signed upload & authenticated retrieval test.
5. **PENDING:** EmailJS live test email delivery from Admin Integrations.
6. **PENDING:** GitHub Actions APK build (`Build Homigo Care APKs`) on `rajahaider50/HOMIGO-CARE-APPs` (runs `flutter gen-l10n`, `flutter analyze`, `flutter test`, `flutter build apk --release`).
7. **PENDING:** Manual confirmation of GitHub Actions repository variables (`HOMIGO_API_BASE_URL`, `HOMIGO_FIRESTORE_DATABASE_ID`, `HOMIGO_FIREBASE_DATABASE_URL`).
8. **PENDING:** 3x physical/emulator device walkthroughs using `docs/PITCH_DEMO_CARD.md`.
