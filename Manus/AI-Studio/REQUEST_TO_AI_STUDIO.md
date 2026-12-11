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

A combined Firebase deploy initially failed because the project contains multiple named Firestore databases. Separate deployments now succeed: RTDB rules publish successfully, and Firestore rules/indexes publish successfully when targeting `firestore:ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e` explicitly. Do not enable billing to fix anything.

Latest live verification: RTDB root read succeeds at `https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app`; the root is currently empty. Both `admin@gmail.com` and `admin@homigocare.pk` exist and are enabled; `admin@homigocare.pk` has the `role: admin` claim. Patient, Professional, and Web Admin Firebase apps are ACTIVE.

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
