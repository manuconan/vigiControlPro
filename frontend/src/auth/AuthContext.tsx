import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { onUnauthorized, tokenStorage } from '../api/client';
import { authApi } from '../api/endpoints';
import type { Role, User } from '../api/types';

interface AuthState {
  user: User | null;
  /** true mientras se comprueba un token guardado al cargar la página */
  initializing: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (username: string, password: string) => Promise<void>;
  logout: () => void;
  hasRole: (...roles: Role[]) => boolean;
  isAdmin: boolean;
  isManager: boolean;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [user, setUser] = useState<User | null>(null);
  const [initializing, setInitializing] = useState(() => tokenStorage.get() !== null);

  const logout = useCallback(() => {
    tokenStorage.clear();
    setUser(null);
    queryClient.clear();
  }, [queryClient]);

  // Token caducado, usuario desactivado o borrado -> fuera
  useEffect(() => onUnauthorized(logout), [logout]);

  // Al recargar la página, recupera la sesión si hay token
  useEffect(() => {
    if (!tokenStorage.get()) return;
    authApi
      .me()
      .then(setUser)
      .catch(() => tokenStorage.clear())
      .finally(() => setInitializing(false));
  }, []);

  const startSession = useCallback(async (token: string) => {
    tokenStorage.set(token);
    setUser(await authApi.me());
  }, []);

  const login = useCallback(
    async (username: string, password: string) => startSession((await authApi.login(username, password)).token),
    [startSession],
  );

  const register = useCallback(
    async (username: string, password: string) => startSession((await authApi.register(username, password)).token),
    [startSession],
  );

  const value = useMemo<AuthState>(() => {
    const hasRole = (...roles: Role[]) => !!user && roles.includes(user.role);
    return {
      user,
      initializing,
      login,
      register,
      logout,
      hasRole,
      isAdmin: hasRole('ROLE_ADMIN'),
      isManager: hasRole('ROLE_ADMIN', 'ROLE_SUPERVISOR'),
    };
  }, [user, initializing, login, register, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth debe usarse dentro de <AuthProvider>');
  return ctx;
}
