import { Routes, Route, Navigate } from 'react-router-dom';
import { ProtectedRoute } from './components/ProtectedRoute';
import { Layout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { EsqueciSenhaPage } from './pages/EsqueciSenhaPage';
import { RedefinirSenhaPage } from './pages/RedefinirSenhaPage';
import { DashboardPage } from './pages/DashboardPage';
import { UsuariosPage } from './pages/UsuariosPage';
import { EquipesPage } from './pages/EquipesPage';
import { DepartamentosPage } from './pages/DepartamentosPage';
import { SegmentosPage } from './pages/SegmentosPage';
import { TarefasPage } from './pages/TarefasPage';
import { MinhasTarefasPage } from './pages/MinhasTarefasPage';
import { AprovacoesPage } from './pages/AprovacoesPage';

export function App() {
  return (
    <Routes>
      {/* Publicas */}
      <Route path="/login" element={<LoginPage />} />
      <Route path="/esqueci-senha" element={<EsqueciSenhaPage />} />
      <Route path="/redefinir-senha" element={<RedefinirSenhaPage />} />

      {/* Protegidas (dentro do Layout) */}
      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/usuarios" element={<UsuariosPage />} />
          <Route path="/equipes" element={<EquipesPage />} />
          <Route path="/departamentos" element={<DepartamentosPage />} />
          <Route path="/segmentos" element={<SegmentosPage />} />
          <Route path="/tarefas" element={<TarefasPage />} />
          <Route path="/minhas-tarefas" element={<MinhasTarefasPage />} />
          <Route path="/aprovacoes" element={<AprovacoesPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
