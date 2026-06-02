import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

/** Bloqueia rotas para quem nao esta logado. */
export function ProtectedRoute() {
  const { usuario, carregando } = useAuth();

  if (carregando) {
    return <div className="centro-tela">Carregando…</div>;
  }
  if (!usuario) {
    return <Navigate to="/login" replace />;
  }
  return <Outlet />;
}
