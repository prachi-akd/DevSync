import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { hasAccessToken, onUnauthorized, setAccessToken } from '../api/client';
import { authApi } from '../api/endpoints';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(!hasAccessToken());

  const logout = useCallback(() => {
    setAccessToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    onUnauthorized(logout);
    if (!hasAccessToken()) return;
    authApi
      .me()
      .then(setUser)
      .catch(logout)
      .finally(() => setReady(true));
  }, [logout]);

  const login = useCallback(async (username, password) => {
    const response = await authApi.login({ username, password });
    setAccessToken(response.accessToken);
    setUser(response.user);
    return response.user;
  }, []);

  const register = useCallback(
    async (username, email, password) => {
      await authApi.register({ username, email, password });
      return login(username, password);
    },
    [login],
  );

  const value = useMemo(() => ({ user, ready, login, register, logout }), [user, ready, login, register, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
