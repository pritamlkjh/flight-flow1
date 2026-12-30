import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios';

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');
export const WS_URL = import.meta.env.VITE_WS_URL || `${API_BASE_URL || (typeof window !== 'undefined' ? window.location.origin : '')}/ws`;

const API = axios.create({
  baseURL: `${API_BASE_URL}/api/v1`,
  timeout: 25000,
});

const TOKEN_KEY = 'ff_access_token';
const REFRESH_KEY = 'ff_refresh_token';
const USER_KEY = 'ff_user';

export const tokenStore = {
  getAccess: () => localStorage.getItem(TOKEN_KEY),
  getRefresh: () => localStorage.getItem(REFRESH_KEY),
  getUser: () => {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  },
  save: (access: string, refresh: string, user: unknown) => {
    localStorage.setItem(TOKEN_KEY, access);
    localStorage.setItem(REFRESH_KEY, refresh);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  },
  clear: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem('admin');
  },
};

API.interceptors.request.use((cfg: InternalAxiosRequestConfig) => {
  const token = tokenStore.getAccess();
  if (token) cfg.headers.Authorization = `Bearer ${token}`;
  return cfg;
});

let refreshing: Promise<string | null> | null = null;

API.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const original = error.config as InternalAxiosRequestConfig & { _retry?: boolean };
    if (error.response?.status === 401 && original && !original._retry && !original.url?.includes('/auth/')) {
      original._retry = true;
      const refreshToken = tokenStore.getRefresh();
      if (refreshToken) {
        try {
          if (!refreshing) {
            refreshing = axios
              .post(`${API_BASE_URL}/api/v1/auth/refresh`, { refreshToken })
              .then((r) => {
                tokenStore.save(r.data.accessToken, r.data.refreshToken, r.data.user);
                return r.data.accessToken as string;
              })
              .catch(() => {
                tokenStore.clear();
                return null;
              })
              .finally(() => {
                refreshing = null;
              });
          }
          const newToken = await refreshing;
          if (newToken) {
            original.headers.Authorization = `Bearer ${newToken}`;
            return API(original);
          }
        } catch {
          tokenStore.clear();
        }
      }
    }
    return Promise.reject(error);
  }
);

export function extractErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as { message?: string; fieldErrors?: Record<string, string> } | undefined;
    if (data?.fieldErrors && Object.keys(data.fieldErrors).length > 0) {
      const first = Object.entries(data.fieldErrors)[0];
      return `${first[0]}: ${first[1]}`;
    }
    if (data?.message) return data.message;
  }
  return fallback;
}

export function formatMoney(amount: number, currency: 'INR' | 'USD' | 'EUR' = 'INR'): string {
  const rate = currency === 'USD' ? 0.012 : currency === 'EUR' ? 0.011 : 1;
  const symbol = currency === 'USD' ? '$' : currency === 'EUR' ? '€' : '₹';
  return `${symbol}${Math.round(amount * rate).toLocaleString('en-IN')}`;
}

export function formatDuration(mins: number): string {
  const h = Math.floor(mins / 60);
  const m = mins % 60;
  return h > 0 ? `${h}h ${m}m` : `${m}m`;
}

export default API;
