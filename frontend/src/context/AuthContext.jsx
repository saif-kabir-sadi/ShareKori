import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  acknowledgeWarningApi,
  fetchMeApi,
  fetchMyWarningsApi,
  loginApi,
  registerApi,
} from '../api/authApi';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [warnings, setWarnings] = useState([]);
  const [loading, setLoading] = useState(true);

  const refreshWarnings = useCallback(async () => {
    try {
      const list = await fetchMyWarningsApi();
      setWarnings(list || []);
    } catch {
      setWarnings([]);
    }
  }, []);

  const refreshUser = useCallback(async () => {
    const token = localStorage.getItem('sharekori_token');
    if (!token) {
      setUser(null);
      setWarnings([]);
      setLoading(false);
      return null;
    }
    try {
      const profile = await fetchMeApi();
      setUser(profile);
      await refreshWarnings();
      return profile;
    } catch {
      localStorage.removeItem('sharekori_token');
      setUser(null);
      setWarnings([]);
      return null;
    } finally {
      setLoading(false);
    }
  }, [refreshWarnings]);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const login = async (credentials) => {
    const res = await loginApi(credentials);
    localStorage.setItem('sharekori_token', res.accessToken);
    setUser(res.user);
    await refreshWarnings();
    return res.user;
  };

  const register = async (payload) => {
    const res = await registerApi(payload);
    localStorage.setItem('sharekori_token', res.accessToken);
    setUser(res.user);
    setWarnings([]);
    return res.user;
  };

  const logout = () => {
    localStorage.removeItem('sharekori_token');
    setUser(null);
    setWarnings([]);
  };

  const acknowledgeWarning = async (warningId) => {
    const updated = await acknowledgeWarningApi(warningId);
    setWarnings((prev) => prev.map((w) => (w.id === warningId ? updated : w)));
    return updated;
  };

  const updatePointsBalance = (userId, points) => {
    setUser((current) => current?.id === userId ? { ...current, points } : current);
  };

  const unacknowledgedWarnings = warnings.filter((w) => !w.acknowledged);

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        warnings,
        unacknowledgedWarnings,
        isAdmin: user?.role === 'ADMIN',
        login,
        register,
        logout,
        refreshUser,
        updatePointsBalance,
        refreshWarnings,
        acknowledgeWarning,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
