/// Build-time non-secret configuration injected via `--dart-define`.
abstract final class AppConfig {
  static const String apiBaseUrl = String.fromEnvironment(
    'HOMIGO_API_BASE_URL',
    defaultValue: 'https://homigocare-complete-admin.vercel.app/api',
  );

  static const String cloudinaryCloudName = String.fromEnvironment(
    'HOMIGO_CLOUDINARY_CLOUD_NAME',
    defaultValue: '',
  );

  static const String firestoreDatabaseId = String.fromEnvironment(
    'HOMIGO_FIRESTORE_DATABASE_ID',
    defaultValue: 'ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e',
  );

  static const String firebaseDatabaseUrl = String.fromEnvironment(
    'HOMIGO_FIREBASE_DATABASE_URL',
    defaultValue:
        'https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app',
  );
}
