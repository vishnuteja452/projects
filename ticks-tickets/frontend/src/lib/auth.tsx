import {
  createContext,
  ReactNode,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";
import {
  AuthProvider as OidcAuthProvider,
  AuthProviderProps,
  useAuth as useOidcAuth,
} from "react-oidc-context";

export type DemoPersona = "all" | "organizer" | "attendee" | "staff";
export type AuthMode = "oidc" | "demo" | "unconfigured";

export interface AppAuthUser {
  access_token: string;
  profile: {
    sub?: string;
    preferred_username?: string;
    email?: string;
  };
}

export interface AppAuthContextValue {
  user: AppAuthUser | null | undefined;
  isLoading: boolean;
  isAuthenticated: boolean;
  error: Error | undefined;
  authMode: AuthMode;
  isDemoMode: boolean;
  signinRedirect: () => Promise<void>;
  signoutRedirect: () => Promise<void>;
  loginWithDemoPersona: (persona: DemoPersona) => Promise<void>;
}

const DEMO_SESSION_KEY = "ticks_tickets_demo_session";
const API_BASE = (import.meta.env.VITE_API_BASE_URL || "").replace(/\/$/, "");

interface StoredDemoSession {
  accessToken: string;
  expiresAt: number;
  profile: {
    sub: string;
    preferred_username: string;
    email: string;
    roles: string[];
  };
}

const AuthContext = createContext<AppAuthContextValue | null>(null);

export const shouldUseExternalOidc = (): boolean => {
  const configuredAuthority = import.meta.env.VITE_OIDC_AUTHORITY?.trim();
  if (configuredAuthority) {
    return true;
  }
  const host = window.location.hostname;
  return host === "localhost" || host === "127.0.0.1";
};

const OidcBridge: React.FC<{ children: ReactNode }> = ({ children }) => {
  const oidc = useOidcAuth();

  const value = useMemo<AppAuthContextValue>(
    () => ({
      user: oidc.user
        ? {
            access_token: oidc.user.access_token,
            profile: oidc.user.profile,
          }
        : null,
      isLoading: oidc.isLoading,
      isAuthenticated: oidc.isAuthenticated,
      error: oidc.error ?? undefined,
      authMode: "oidc",
      isDemoMode: false,
      signinRedirect: () => oidc.signinRedirect(),
      signoutRedirect: () => oidc.signoutRedirect(),
      loginWithDemoPersona: async () => {
        throw new Error("Demo login is disabled when external OIDC is active");
      },
    }),
    [oidc],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

const readStoredDemoSession = (): StoredDemoSession | null => {
  try {
    const raw = sessionStorage.getItem(DEMO_SESSION_KEY);
    if (!raw) {
      return null;
    }
    const parsed = JSON.parse(raw) as StoredDemoSession;
    const nowSeconds = Math.floor(Date.now() / 1000);
    if (!parsed.accessToken || !parsed.expiresAt || parsed.expiresAt <= nowSeconds) {
      sessionStorage.removeItem(DEMO_SESSION_KEY);
      return null;
    }
    return parsed;
  } catch {
    sessionStorage.removeItem(DEMO_SESSION_KEY);
    return null;
  }
};

const DemoAuthProvider: React.FC<{
  children: ReactNode;
  onNavigateLogin: () => void;
  onNavigateHome: () => void;
}> = ({ children, onNavigateLogin, onNavigateHome }) => {
  const [session, setSession] = useState<StoredDemoSession | null>(() =>
    readStoredDemoSession(),
  );
  const [authMode, setAuthMode] = useState<AuthMode>("demo");
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<Error | undefined>();

  useEffect(() => {
    let active = true;
    const loadMode = async () => {
      try {
        const res = await fetch(`${API_BASE}/api/v1/auth/mode`);
        if (res.ok) {
          const data = (await res.json()) as { mode?: AuthMode };
          if (active && data.mode) {
            setAuthMode(data.mode);
          }
        }
      } catch {
        // Keep default mode so UI stays usable if network check fails transiently
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    };
    loadMode();
    return () => {
      active = false;
    };
  }, []);

  const signinRedirect = useCallback(async () => {
    if (window.location.pathname !== "/login") {
      localStorage.setItem(
        "redirectPath",
        window.location.pathname + window.location.search,
      );
      onNavigateLogin();
    }
  }, [onNavigateLogin]);

  const signoutRedirect = useCallback(async () => {
    sessionStorage.removeItem(DEMO_SESSION_KEY);
    setSession(null);
    setError(undefined);
    onNavigateHome();
  }, [onNavigateHome]);

  const loginWithDemoPersona = useCallback(async (persona: DemoPersona) => {
    setError(undefined);
    const response = await fetch(`${API_BASE}/api/v1/auth/demo-login`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ persona }),
    });

    const data = await response.json().catch(() => null);
    if (!response.ok || !data?.accessToken) {
      const message = data?.error || `Demo sign-in failed (${response.status})`;
      const err = new Error(message);
      setError(err);
      throw err;
    }

    const nextSession = data as StoredDemoSession;
    sessionStorage.setItem(DEMO_SESSION_KEY, JSON.stringify(nextSession));
    setSession(nextSession);
  }, []);

  const value = useMemo<AppAuthContextValue>(
    () => ({
      user: session
        ? {
            access_token: session.accessToken,
            profile: session.profile,
          }
        : null,
      isLoading,
      isAuthenticated: Boolean(session?.accessToken),
      error,
      authMode,
      isDemoMode: authMode === "demo",
      signinRedirect,
      signoutRedirect,
      loginWithDemoPersona,
    }),
    [
      session,
      isLoading,
      error,
      authMode,
      signinRedirect,
      signoutRedirect,
      loginWithDemoPersona,
    ],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const AppAuthProvider: React.FC<{
  children: ReactNode;
  oidcConfig: AuthProviderProps;
  onNavigateLogin: () => void;
  onNavigateHome: () => void;
}> = ({ children, oidcConfig, onNavigateLogin, onNavigateHome }) => {
  if (shouldUseExternalOidc()) {
    return (
      <OidcAuthProvider {...oidcConfig}>
        <OidcBridge>{children}</OidcBridge>
      </OidcAuthProvider>
    );
  }

  return (
    <DemoAuthProvider
      onNavigateLogin={onNavigateLogin}
      onNavigateHome={onNavigateHome}
    >
      {children}
    </DemoAuthProvider>
  );
};

export const useAuth = (): AppAuthContextValue => {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within AppAuthProvider");
  }
  return ctx;
};
