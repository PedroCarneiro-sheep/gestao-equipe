import axios from 'axios';

// Cliente axios padrao. Mantem cookies HttpOnly (sessao JWT)
// e usa caminho relativo /api (proxy do Vite -> Spring Boot, preservando o Host
// pro TenantFilter resolver o subdominio).
export const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.response.use(
  (resp) => resp,
  (error) => {
    const status = error?.response?.status;
    const url: string = error?.config?.url ?? '';
    // 401 fora das rotas de auth => sessao expirou; manda pro login.
    // (chamadas /auth/* tratam o proprio 401 — evita loop de redirect.)
    const naRotaLogin = window.location.pathname.startsWith('/login');
    if (status === 401 && !url.includes('/auth/') && !naRotaLogin) {
      window.location.href = '/login';
    }
    return Promise.reject(error);
  },
);

/** Extrai a mensagem de erro do backend (ProblemDetail / ResponseStatusException). */
export function mensagemErro(error: unknown, fallback = 'Erro inesperado'): string {
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const data: any = (error as any)?.response?.data;
  return data?.mensagem || data?.detail || data?.erro || data?.message || fallback;
}
