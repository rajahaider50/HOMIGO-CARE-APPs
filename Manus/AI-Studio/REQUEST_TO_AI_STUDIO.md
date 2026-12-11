# Request to AI Studio — Free Firebase setup for HOMIGO CARE

We are building HOMIGO CARE on the Firebase Spark/free plan. Billing and Blaze must remain disabled. We will not use Firebase Storage or Cloud Functions. Cloudinary is the only file/document upload service; Vercel serverless API routes may use Firebase Admin SDK, but no Firebase Functions should be added.

## Current project

- Firebase project: `gen-lang-client-0790075532`
- Owner account: `aunabbas42201@gmail.com`
- Android packages: `pk.homigocare.patient`, `pk.homigocare.professional`
- Current repository: `https://github.com/rajahaider50/HOMIGO-CARE-APPs`
- Firestore rules source: `firebase/firestore.rules`
- Realtime Database rules source: `firebase/database.rules.json`

## Important evidence

Firebase currently reports three Firestore databases:

1. `ai-studio-android-homigoca-24b3df66-dda1-4227-8dd0-2416c1259fb7` — `freeTier: false`
2. `ai-studio-android-homigoca-7bf03142-f9ce-49fe-9bbf-4edb71dbafcb` — `freeTier: false`
3. `ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` — `freeTier: true`

The source currently points to database 1 in several defaults and documentation files. We need a safe, explicit answer on whether database 3 is the correct free-tier target for this project or whether the `(default)` database should be used instead.

Realtime Database validation reports: `No default Realtime Database instance found for project gen-lang-client-0790075532`.

A Firebase deploy attempt for `firestore,database` failed on the Spark project. Do not enable billing to fix it. Explain the exact free-plan-compatible manual console steps needed to create/configure a Realtime Database and publish rules, or confirm that the product is unavailable for this project without billing.

## Required response

Please reply in `RESPONSE_FROM_AI_STUDIO.md` with:

1. The correct free-tier Firestore database ID and why.
2. Whether the current Firestore design, composite indexes, and security rules are Spark-compatible.
3. Whether Realtime Database can be created and used on Spark for this project, including its correct region and URL format.
4. Exact Firebase Console steps to publish Firestore rules/indexes and RTDB rules without enabling billing.
5. Any source-code changes required to remove paid-only or Storage/Functions assumptions.
6. Exact environment variables needed in Vercel and GitHub Actions, with secret values omitted.
7. A concise verification checklist for Auth, Firestore, RTDB, Cloudinary, and the Admin installer.

Do not propose Blaze, billing, Firebase Storage, or Cloud Functions. If a requested action cannot be done on Spark, mark it as blocked and provide the smallest manual alternative.
