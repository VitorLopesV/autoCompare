import { useQueryClient } from '@tanstack/react-query';
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { api, onUnauthorized, tokenStore } from '../lib/api';

export type Usuario = { id: string; nome: string; email: string };

type AuthState =
  | { status: 'checking'; user: null }
  | { status: 'anonymous'; user: null; expired?: boolean }
  | { status: 'authenticated'; user: Usuario };

type AuthContextValue = AuthState & {
  login: (email: string, senha: string) => Promise<void>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [state, setState] = useState<AuthState>(() =>
    tokenStore.get() ? { status: 'checking', user: null } : { status: 'anonymous', user: null },
  );

  // Ao abrir o app com um token salvo, confirma com o back-end quem é o usuário.
  useEffect(() => {
    if (state.status !== 'checking') return;
    let cancelled = false;
    api
      .get<Usuario>('/auth/me', { skipAuthRedirect: true })
      .then((user) => !cancelled && setState({ status: 'authenticated', user }))
      .catch(() => {
        if (cancelled) return;
        tokenStore.clear();
        setState({ status: 'anonymous', user: null });
      });
    return () => {
      cancelled = true;
    };
  }, [state.status]);

  // Qualquer 401 da API encerra a sessão e leva ao login.
  useEffect(
    () =>
      onUnauthorized(() => {
        queryClient.clear();
        setState({ status: 'anonymous', user: null, expired: true });
      }),
    [queryClient],
  );

  const login = useCallback(async (email: string, senha: string) => {
    const res = await api.post<{ token: string; usuario: Usuario }>(
      '/auth/login',
      { email, senha },
      { skipAuthRedirect: true },
    );
    tokenStore.set(res.token);
    setState({ status: 'authenticated', user: res.usuario });
  }, []);

  const logout = useCallback(async () => {
    try {
      await api.post('/auth/logout', undefined, { skipAuthRedirect: true });
    } catch {
      // Sair funciona mesmo sem resposta do servidor.
    }
    tokenStore.clear();
    queryClient.clear();
    setState({ status: 'anonymous', user: null });
  }, [queryClient]);

  const value = useMemo(() => ({ ...state, login, logout }), [state, login, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth precisa estar dentro de <AuthProvider>');
  return ctx;
}
