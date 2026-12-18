import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { authApi } from '../services/api/auth';
import { getStoredToken, getStoredUser, clearSession } from '../services/api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getStoredUser());
  const [token, setToken] = useState(() => getStoredToken());
  const [loading, setLoading] = useState(true);
  const [sessionExpiredMessage, setSessionExpiredMessage] = useState(null);

  // Validate session against backend on initial mount
  useEffect(() => {
    let isMounted = true;
    async function initAuth() {
      const storedToken = getStoredToken();
      if (!storedToken) {
        if (isMounted) setLoading(false);
        return;
      }
      try {
        const result = await authApi.verifySession({ suppressSessionExpired: true });
        if (isMounted && result?.user) {
          setUser(result.user);
          setToken(storedToken);
        }
      } catch (err) {
        if (isMounted) {
          setUser(null);
          setToken(null);
        }
      } finally {
        if (isMounted) setLoading(false);
      }
    }

    initAuth();

    // Listen for custom session expired event from API client
    const handleSessionExpired = (e) => {
      const hadActiveAdminSession = Boolean(getStoredToken()) && getStoredUser()?.role === 'ADMIN';
      setUser(null);
      setToken(null);
      clearSession();
      if (hadActiveAdminSession) {
        setSessionExpiredMessage(
          e?.detail?.message || 'Your administrator session has expired or was opened on another device.'
        );
      }
    };

    window.addEventListener('quizora:session-expired', handleSessionExpired);
    return () => {
      isMounted = false;
      window.removeEventListener('quizora:session-expired', handleSessionExpired);
    };
  }, []);

  const login = useCallback(async (email, password, remember = true) => {
    const data = await authApi.login(email, password, remember);
    setUser(data.user);
    setToken(data.token);
    setSessionExpiredMessage(null);
    return data;
  }, []);

  const pinLogin = useCallback(async (email, pin, remember = true) => {
    const data = await authApi.pinLogin(email, pin, remember);
    setUser(data.user);
    setToken(data.token);
    setSessionExpiredMessage(null);
    return data;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
      setToken(null);
      clearSession();
    }
  }, []);

  const refreshUser = useCallback(async () => {
    try {
      const result = await authApi.verifySession();
      if (result?.user) {
        setUser(result.user);
      }
      return result?.user;
    } catch (err) {
      return null;
    }
  }, []);

  const value = {
    user,
    token,
    isAuthenticated: !!token && !!user,
    isAdmin: user?.role === 'ADMIN',
    isStudent: user?.role === 'STUDENT',
    loading,
    sessionExpiredMessage,
    dismissSessionExpired: () => setSessionExpiredMessage(null),
    login,
    pinLogin,
    logout,
    refreshUser,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}

export default AuthContext;
