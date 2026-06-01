import axios from 'axios';

// Cliente axios padrao. Mantem cookies HttpOnly (sessao JWT)
// e usa caminho relativo /api (proxy do Vite -> Spring Boot em 8080).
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
    // 401 -> sessao expirou; redirecionar para login (implementar quando rota /login existir)
    if (error?.response?.status === 401 && !window.location.pathname.startsWith('/login')) {
      // window.location.href = '/login';
    }
    return Promise.reject(error);
  },
);
