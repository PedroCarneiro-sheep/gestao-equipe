import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { api } from '../lib/api';
import type { SessionInfo, Usuario } from '../types';

interface AuthContextValue {
  usuario: Usuario | null;
  slug: string | null;
  carregando: boolean;
  login: (email: string, senha: string) => Promise<void>;
  logout: () => Promise<void>;
  recarregar: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null);
  const [slug, setSlug] = useState<string | null>(null);
  const [carregando, setCarregando] = useState(true);

  async function recarregar() {
    try {
      const { data } = await api.get<SessionInfo>('/auth/me');
      setUsuario(data.usuario);
      setSlug(data.slug);
    } catch {
      setUsuario(null);
      setSlug(null);
    }
  }

  useEffect(() => {
    recarregar().finally(() => setCarregando(false));
  }, []);

  async function login(email: string, senha: string) {
    const { data } = await api.post<SessionInfo>('/auth/login', { email, senha });
    setUsuario(data.usuario);
    setSlug(data.slug);
  }

  async function logout() {
    try {
      await api.post('/auth/logout');
    } finally {
      setUsuario(null);
      setSlug(null);
    }
  }

  return (
    <AuthContext.Provider value={{ usuario, slug, carregando, login, logout, recarregar }}>
      {children}
    </AuthContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth deve ser usado dentro de AuthProvider');
  return ctx;
}
