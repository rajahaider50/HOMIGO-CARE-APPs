import { initializeApp, getApps, type FirebaseApp } from 'firebase/app';
import {
  browserLocalPersistence,
  getAuth,
  setPersistence,
  type Auth,
} from 'firebase/auth';
import { getDatabase, type Database } from 'firebase/database';
import {
  getFirestore,
  initializeFirestore,
  memoryLocalCache,
  persistentLocalCache,
  type Firestore,
} from 'firebase/firestore';

const DEFAULT_FIRESTORE_DATABASE_ID =
  'ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e';
const DEFAULT_FIREBASE_DATABASE_URL =
  'https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app';

const projectId = import.meta.env.VITE_FIREBASE_PROJECT_ID?.trim() || '';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY?.trim() || '',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN?.trim() || '',
  projectId,
  appId: import.meta.env.VITE_FIREBASE_APP_ID?.trim() || '',
  databaseURL:
    import.meta.env.VITE_FIREBASE_DATABASE_URL?.trim() ||
    (projectId === 'gen-lang-client-0790075532'
      ? DEFAULT_FIREBASE_DATABASE_URL
      : ''),
};

export const isFirebaseWebConfigured = Boolean(
  firebaseConfig.apiKey &&
    firebaseConfig.projectId &&
    firebaseConfig.appId &&
    firebaseConfig.authDomain,
);

let appInstance: FirebaseApp | null = null;
let authInstance: Auth | null = null;
let dbInstance: Firestore | null = null;
let rtdbInstance: Database | null = null;

export function getFirebaseApp(): FirebaseApp | null {
  if (!isFirebaseWebConfigured) {
    return null;
  }
  if (appInstance) return appInstance;
  const existing = getApps();
  appInstance = existing.length > 0 ? existing[0] : initializeApp(firebaseConfig);
  return appInstance;
}

export function getClientAuth(): Auth | null {
  const app = getFirebaseApp();
  if (!app) return null;
  if (!authInstance) {
    authInstance = getAuth(app);
    void setPersistence(authInstance, browserLocalPersistence).catch(() => undefined);
  }
  return authInstance;
}

export function getClientDb(): Firestore | null {
  const app = getFirebaseApp();
  if (!app) return null;
  if (!dbInstance) {
    const databaseId =
      import.meta.env.VITE_FIREBASE_DATABASE_ID?.trim() ||
      DEFAULT_FIRESTORE_DATABASE_ID;
    try {
      dbInstance = initializeFirestore(
        app,
        { localCache: persistentLocalCache() },
        databaseId,
      );
    } catch {
      try {
        dbInstance = initializeFirestore(
          app,
          { localCache: memoryLocalCache() },
          databaseId,
        );
      } catch {
        dbInstance = databaseId ? getFirestore(app, databaseId) : getFirestore(app);
      }
    }
  }
  return dbInstance;
}

export function getClientRtdb(): Database | null {
  const app = getFirebaseApp();
  if (!app || !firebaseConfig.databaseURL) return null;
  if (!rtdbInstance) {
    rtdbInstance = getDatabase(app);
  }
  return rtdbInstance;
}
