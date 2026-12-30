import { createContext, useContext, useState, useEffect, type ReactNode } from 'react';
import API, { tokenStore } from '../api/api';
import type { User, Preferences } from '../types/types';

export type Currency = 'INR' | 'USD' | 'EUR';

interface AuthContextValue {
  user: User | null;
  preferences: Preferences | null;
  currency: Currency;
  setCurrency: (c: Currency) => void;
  login: (email: string, password: string) => Promise<User>;
  register: (fullName: string, email: string, phone: string, password: string) => Promise<User>;
  googleLogin: (idToken: string) => Promise<User>;
  demoLogin: (role: 'USER' | 'ADMIN') => Promise<User>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
  setPreferencesState: (p: Preferences) => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export const AuthProvider = ({ children }: { children: ReactNode }) => {
  const [user, setUser] = useState<User | null>(() => tokenStore.getUser());
  const [preferences, setPreferences] = useState<Preferences | null>(null);
  const [currency, setCurrency] = useState<Currency>('INR');

  const refreshProfile = async () => {
    if (!tokenStore.getAccess()) return;
    try {
      const [meRes, prefRes] = await Promise.all([API.get('/profile/me'), API.get('/preferences')]);
      setUser(meRes.data);
      setPreferences(prefRes.data);
      const access = tokenStore.getAccess();
      const refresh = tokenStore.getRefresh();
      if (access && refresh) tokenStore.save(access, refresh, meRes.data);
    } catch {
      // Ignored if token expired completely
    }
  };

  useEffect(() => {
    refreshProfile();
  }, []);

  const handleAuth = (data: { accessToken: string; refreshToken: string; user: User }) => {
    tokenStore.save(data.accessToken, data.refreshToken, data.user);
    setUser(data.user);
    API.get('/preferences').then((r) => setPreferences(r.data)).catch(() => {});
    return data.user;
  };

  const login = async (email: string, password: string) => {
    const res = await API.post('/auth/login', { email, password });
    return handleAuth(res.data);
  };

  const register = async (fullName: string, email: string, phone: string, password: string) => {
    const res = await API.post('/auth/register', { fullName, email, phone, password });
    return handleAuth(res.data);
  };

  const googleLogin = async (idToken: string) => {
    const res = await API.post('/auth/google', { idToken });
    return handleAuth(res.data);
  };

  const demoLogin = async (role: 'USER' | 'ADMIN') => {
    const res = await API.post('/auth/demo', { role });
    return handleAuth(res.data);
  };

  const logout = async () => {
    try {
      await API.post('/auth/logout', { refreshToken: tokenStore.getRefresh() });
    } catch {
      // Ignore network errors on logout
    }
    tokenStore.clear();
    setUser(null);
    setPreferences(null);
  };

  return (
    <AuthContext.Provider
      value={{ user, preferences, currency, setCurrency, login, register, googleLogin, demoLogin, logout, refreshProfile, setPreferencesState: setPreferences }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
