import { useAuth } from '../auth/AuthContext';
import { NIVEL_LABEL } from '../types';

/**
 * Placeholder de dashboard. Os indicadores reais (carga, sobrecarga, comparativo
 * por equipe) entram na Fase 6 — aqui so confirmamos a sessao e o nivel.
 */
export function DashboardPage() {
  const { usuario, slug } = useAuth();
  if (!usuario) return null;

  return (
    <div className="page">
      <h1>Olá, {usuario.nome.split(' ')[0]} 👋</h1>
      <div className="cards">
        <div className="card">
          <span className="card-rotulo">Organização</span>
          <strong>{slug}</strong>
        </div>
        <div className="card">
          <span className="card-rotulo">Seu nível</span>
          <strong>{NIVEL_LABEL[usuario.nivel]}</strong>
        </div>
        <div className="card">
          <span className="card-rotulo">Email</span>
          <strong>{usuario.email}</strong>
        </div>
      </div>
      <p className="nota">
        Os indicadores de tarefas e equipes aparecerão aqui na Fase 6 (dashboards).
        Por enquanto, a Fase 2 entrega autenticação e gestão de usuários.
      </p>
    </div>
  );
}
