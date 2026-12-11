import {
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut,
  type User,
} from 'firebase/auth';
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { ApiError, apiRequest } from '../lib/api';
import { adminConsole } from '../lib/console';
import { getClientAuth, isFirebaseWebConfigured } from '../lib/firebase';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  authError: string | null;
  isConfigured: boolean;
  signInAdmin: (email: string, password: string) => Promise<boolean>;
  logout: () => Promise<void>;
  clearAuthError: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

async function verifyAndEnsureAdminSession(nextUser: User): Promise<void> {
  let tokenResult = await nextUser.getIdTokenResult(true);
  if (tokenResult.claims.role === 'admin') {
    // Idempotently ensure baseline system docs exist on session resume/login too
    try {
      await apiRequest('/api/admin/ensure-session', { method: 'POST' });
    } catch (err) {
      adminConsole.warn(
        'AUTH',
        'Admin ensure-session background check returned a warning (existing claim kept).',
        err,
      );
    }
    return;
  }

  // Claim not yet assigned (e.g., admin@gmail.com freshly created in Firebase Console)
  await apiRequest('/api/admin/ensure-session', { method: 'POST' });
  tokenResult = await nextUser.getIdTokenResult(true);
  if (tokenResult.claims.role !== 'admin') {
    throw new ApiError(
      403,
      'NOT_AUTHORISED',
      'Admin role claim was not granted for this account.',
    );
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState<boolean>(isFirebaseWebConfigured);
  const [authError, setAuthError] = useState<string | null>(null);

  useEffect(() => {
    const auth = getClientAuth();
    if (!auth) {
      setLoading(false);
      return;
    }

    const unsub = onAuthStateChanged(auth, async (nextUser) => {
      if (!nextUser) {
        setUser(null);
        setLoading(false);
        return;
      }

      try {
        await verifyAndEnsureAdminSession(nextUser);
        setUser(nextUser);
        setAuthError(null);
        adminConsole.info(
          'AUTH',
          `Signed in as admin ${nextUser.email || nextUser.uid}`,
        );
      } catch (err) {
        adminConsole.error('AUTH', 'Admin session verification failed', err);
        await signOut(auth).catch(() => undefined);
        setUser(null);
        if (err instanceof ApiError && err.status === 403) {
          setAuthError('NOT_AUTHORISED');
        } else if (err instanceof ApiError) {
          setAuthError(`${err.code}: ${err.message}`);
        } else {
          setAuthError(
            err instanceof Error ? err.message : 'Admin session check failed.',
          );
        }
      } finally {
        setLoading(false);
      }
    });

    return () => unsub();
  }, []);

  const signInAdmin = async (email: string, password: string): Promise<boolean> => {
    const auth = getClientAuth();
    if (!auth) {
      setAuthError('FIREBASE_NOT_CONFIGURED');
      return false;
    }
    setAuthError(null);
    const cred = await signInWithEmailAndPassword(auth, email.trim(), password);
    try {
      await verifyAndEnsureAdminSession(cred.user);
      setUser(cred.user);
      adminConsole.info(
        'AUTH',
        `Admin login verified & initialized for ${cred.user.email || cred.user.uid}`,
      );
      return true;
    } catch (err) {
      adminConsole.error('AUTH', 'Admin role check/init failed after login', err);
      await signOut(auth).catch(() => undefined);
      setUser(null);
      if (err instanceof ApiError && err.status === 403) {
        setAuthError('NOT_AUTHORISED');
      } else if (err instanceof ApiError) {
        setAuthError(`${err.code}: ${err.message}`);
      } else {
        setAuthError(
          err instanceof Error ? err.message : 'Failed to initialize admin session.',
        );
      }
      return false;
    }
  };

  const logout = async () => {
    const auth = getClientAuth();
    if (auth) {
      await signOut(auth);
    }
    setUser(null);
    adminConsole.info('AUTH', 'Admin logged out');
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        authError,
        isConfigured: isFirebaseWebConfigured,
        signInAdmin,
        logout,
        clearAuthError: () => setAuthError(null),
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
