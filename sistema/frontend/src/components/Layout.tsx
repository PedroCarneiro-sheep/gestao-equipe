import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { usePermissao } from '../auth/usePermissao';
import { NIVEL_LABEL } from '../types';

export function Layout() {
  const { usuario, slug, logout } = useAuth();
  const { podeCriarUsuarios } = usePermissao();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate('/login');
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-marca">
          <strong>Gestão de Equipe</strong>
          {slug && <span className="chip">{slug}</span>}
        </div>
        <nav className="topbar-nav">
          <NavLink to="/" end>Dashboard</NavLink>
          {podeCriarUsuarios && <NavLink to="/usuarios">Usuários</NavLink>}
        </nav>
        <div className="topbar-user">
          {usuario && (
            <span className="user-info">
              {usuario.nome}
              <small>{NIVEL_LABEL[usuario.nivel]}</small>
            </span>
          )}
          <button className="btn-secundario" onClick={handleLogout}>Sair</button>
        </div>
      </header>
      <main className="conteudo">
        <Outlet />
      </main>
    </div>
  );
}
