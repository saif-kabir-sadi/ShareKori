import { useCallback, useEffect, useState } from 'react';
import {
  acknowledgeWarningApi,
  fetchMeApi,
  fetchMyWarningsApi,
  loginApi,
  registerApi,
} from '../api/authApi';

import { AuthContext } from './authState';

async function loadWarnings() {
  try {
    return (await fetchMyWarningsApi()) || [];
  } catch {
    return [];
  }
}

async function loadSession() {
  const token = localStorage.getItem('sharekori_token');
  if (!token) return { token, user: null, warnings: [] };
  try {
    const user = await fetchMeApi();
    return { token, user, warnings: await loadWarnings() };
  } catch {
    return { token, user: null, warnings: [], invalid: true };
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [warnings, setWarnings] = useState([]);
  const [loading, setLoading] = useState(true);

  const refreshWarnings = useCallback(async () => {
    const token = localStorage.getItem('sharekori_token');
    const list = await loadWarnings();
    if (localStorage.getItem('sharekori_token') === token) setWarnings(list);
  }, []);

  const applySession = useCallback((session) => {
    setLoading(false);
    if (session.token !== localStorage.getItem('sharekori_token')) return null;
    if (session.invalid) localStorage.removeItem('sharekori_token');
    setUser(session.user);
    setWarnings(session.warnings);
    return session.user;
  }, []);

  const refreshUser = useCallback(() => loadSession().then(applySession), [applySession]);

  useEffect(() => {
    let active = true;
    loadSession().then((session) => {
      if (active) applySession(session);
    });
    return () => {
      active = false;
    };
  }, [applySession]);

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
